package com.pixelpods.app.protocol

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.os.ParcelUuid
import android.util.Log
import com.pixelpods.app.protocol.AapProtocol.toHex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.UUID

class AapL2capClient(
    private val scope: CoroutineScope,
    private val onConnected: (String) -> Unit,
    private val onDisconnected: (String) -> Unit,
    private val onEvent: (AapEvent) -> Unit,
    private val onLog: (String) -> Unit
) {
    @Volatile
    private var socket: BluetoothSocket? = null
    @Volatile
    private var activeAddress: String? = null
    private var readerJob: Job? = null

    val isConnected: Boolean
        get() = socket?.isConnected == true

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice, force: Boolean = false) {
        if (!force && activeAddress == device.address && readerJob?.isActive == true) {
            return
        }
        disconnect()
        activeAddress = device.address
        readerJob = scope.launch(Dispatchers.IO) {
            var attempt = 0
            while (isActive) {
                attempt++
                val (createdSocket, methodUsed) = createAapSocket(device)
                if (createdSocket == null) {
                    val msg = "Не удалось создать L2CAP сокет (попытка $attempt)"
                    Log.w(TAG, msg)
                    onLog(msg)
                    onDisconnected(msg)
                    delay(5000)
                    continue
                }

                try {
                    val connMsg = "Подключение AAP [$methodUsed] к ${device.name ?: device.address}..."
                    Log.i(TAG, connMsg)
                    onLog(connMsg)
                    createdSocket.connect()
                    socket = createdSocket
                    val maxRx = runCatching { createdSocket.maxReceivePacketSize }.getOrDefault(-1)
                    val maxTx = runCatching { createdSocket.maxTransmitPacketSize }.getOrDefault(-1)
                    Log.i(TAG, "AAP подключён ($methodUsed) MTU rx=$maxRx tx=$maxTx")
                    onLog("AAP подключён ($methodUsed) MTU rx=$maxRx tx=$maxTx")
                    onConnected(methodUsed)

                    // Handshake sequence
                    sendRaw(AapProtocol.HANDSHAKE)
                    delay(150)
                    sendRaw(AapProtocol.REQUEST_NOTIFICATIONS)
                    delay(100)
                    sendRaw(AapProtocol.REQUEST_FEATURES)

                    val input = createdSocket.inputStream
                    val buffer = ByteArray(4096)
                    var headPacketCounter = 0
                    while (isActive && createdSocket.isConnected) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        val packet = buffer.copyOf(read)
                        val isHighFreqHeadPacket = packet.size >= 50 &&
                            packet[0] == 0x04.toByte() &&
                            packet[4] == 0x17.toByte() &&
                            packet[5] == 0x00.toByte()
                        if (!isHighFreqHeadPacket || headPacketCounter < 5) {
                            val hexLine = "RX (${packet.size}B): ${packet.toHex().take(180)}"
                            Log.i(TAG, hexLine)
                            onLog(hexLine)
                        }
                        if (isHighFreqHeadPacket) {
                            headPacketCounter++
                        }
                        AapProtocol.parsePacket(packet)?.let { onEvent(it) }
                    }
                } catch (e: IOException) {
                    Log.w(TAG, "AAP IO ошибка: ${e.message}")
                    onLog("AAP IO ошибка: ${e.message}")
                } catch (e: SecurityException) {
                    Log.w(TAG, "AAP нет разрешения: ${e.message}")
                    onLog("AAP нет разрешения: ${e.message}")
                    onDisconnected("Нет разрешения Bluetooth")
                    return@launch
                } catch (e: Exception) {
                    Log.w(TAG, "AAP ошибка: ${e.javaClass.simpleName}: ${e.message}")
                    onLog("AAP ошибка: ${e.javaClass.simpleName}: ${e.message}")
                } finally {
                    runCatching { createdSocket.close() }
                    if (socket == createdSocket) socket = null
                }

                onDisconnected("Переподключение AAP...")
                if (!isActive) break
                delay(3000)
            }
        }
    }

    fun disconnect() {
        activeAddress = null
        readerJob?.cancel()
        readerJob = null
        runCatching { socket?.close() }
        socket = null
    }

    fun sendRaw(bytes: ByteArray): Boolean {
        val current = socket ?: return false
        if (!current.isConnected) return false
        return try {
            current.outputStream.write(bytes)
            current.outputStream.flush()
            val txLine = "TX (${bytes.size}B): ${bytes.toHex().take(120)}"
            Log.i(TAG, txLine)
            onLog(txLine)
            true
        } catch (e: Exception) {
            Log.w(TAG, "TX ошибка: ${e.message}")
            onLog("TX ошибка: ${e.message}")
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAapSocket(device: BluetoothDevice): Pair<BluetoothSocket?, String> {
        // Strategy 1: Hidden BluetoothDevice.createL2capSocket(int)
        runCatching {
            val method = BluetoothDevice::class.java.getMethod(
                "createL2capSocket",
                Int::class.javaPrimitiveType
            )
            val s = method.invoke(device, AapProtocol.L2CAP_PSM) as? BluetoothSocket
            if (s != null) return s to "createL2capSocket(0x1001)"
        }.onFailure {
            Log.d(TAG, "createL2capSocket unavailable: ${it.message}")
        }

        // Strategy 2: Hidden BluetoothDevice.createInsecureL2capSocket(int)
        runCatching {
            val method = BluetoothDevice::class.java.getMethod(
                "createInsecureL2capSocket",
                Int::class.javaPrimitiveType
            )
            val s = method.invoke(device, AapProtocol.L2CAP_PSM) as? BluetoothSocket
            if (s != null) return s to "createInsecureL2capSocket(0x1001)"
        }.onFailure {
            Log.d(TAG, "createInsecureL2capSocket unavailable: ${it.message}")
        }

        // Strategy 3: Hidden BluetoothSocket constructor with TYPE_L2CAP = 3
        runCatching {
            val constructors = BluetoothSocket::class.java.declaredConstructors
            for (ctor in constructors) {
                val p = ctor.parameterTypes
                // (int type, int fd, boolean auth, boolean encrypt, BluetoothDevice device, int port, ParcelUuid uuid)
                if (p.size == 7 &&
                    p[0] == Int::class.javaPrimitiveType &&
                    p[1] == Int::class.javaPrimitiveType &&
                    p[2] == Boolean::class.javaPrimitiveType &&
                    p[3] == Boolean::class.javaPrimitiveType &&
                    p[4] == BluetoothDevice::class.java &&
                    p[5] == Int::class.javaPrimitiveType &&
                    p[6] == ParcelUuid::class.java
                ) {
                    ctor.isAccessible = true
                    val s = ctor.newInstance(
                        3, // TYPE_L2CAP
                        -1,
                        true,
                        true,
                        device,
                        AapProtocol.L2CAP_PSM,
                        null
                    ) as BluetoothSocket
                    return s to "BluetoothSocket(TYPE_L2CAP, 7-arg)"
                }
                // Android 14+ variant: (int type, boolean auth, boolean encrypt, BluetoothDevice device, int port, ParcelUuid uuid)
                if (p.size == 6 &&
                    p[0] == Int::class.javaPrimitiveType &&
                    p[1] == Boolean::class.javaPrimitiveType &&
                    p[2] == Boolean::class.javaPrimitiveType &&
                    p[3] == BluetoothDevice::class.java &&
                    p[4] == Int::class.javaPrimitiveType &&
                    p[5] == ParcelUuid::class.java
                ) {
                    ctor.isAccessible = true
                    val s = ctor.newInstance(
                        3, // TYPE_L2CAP
                        true,
                        true,
                        device,
                        AapProtocol.L2CAP_PSM,
                        null
                    ) as BluetoothSocket
                    return s to "BluetoothSocket(TYPE_L2CAP, 6-arg)"
                }
            }
        }.onFailure {
            Log.d(TAG, "BluetoothSocket ctor reflection failed: ${it.message}")
        }

        // Strategy 4: RFCOMM fallback using Apple AAP UUID
        runCatching {
            val s = device.createInsecureRfcommSocketToServiceRecord(
                UUID.fromString(AapProtocol.AAP_SERVICE_UUID)
            )
            return s to "RFCOMM(AAP_UUID)"
        }.onFailure {
            Log.d(TAG, "RFCOMM fallback failed: ${it.message}")
        }

        return null to "none"
    }

    companion object {
        private const val TAG = "AapL2capClient"
    }
}
