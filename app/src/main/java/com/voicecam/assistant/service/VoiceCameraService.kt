package com.voicecam.assistant.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.voicecam.assistant.R
import java.util.Locale

/**
 * 语音相机无障碍服务
 * 负责监听相机应用启动并进行语音控制
 */
class VoiceCameraService : AccessibilityService() {

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var isCameraActive = false
    private var audioManager: AudioManager? = null
    private var vibrator: Vibrator? = null
    
    // 已知的相机应用包名列表
    private val cameraPackages = setOf(
        "com.android.camera",
        "com.android.camera2",
        "com.google.android.GoogleCamera",
        "com.google.android.apps.camera",
        "com.sec.android.app.camera",
        "com.samsung.android.camera",
        "com.xiaomi.camera",
        "com.huawei.camera",
        "com.huawei.systemmanager",
        "com.oppo.camera",
        "com.vivo.camera",
        "com.oneplus.camera",
        "com.htc.camera",
        "com.lenovo.camera",
        "com.sonyericsson.camera",
        "com.motorola.camera",
        "com.lge.camera",
        "com.meizu.camera",
        "com.smartisanos.camera"
    )
    
    // 触发关键词
    private val triggerKeywords = listOf("拍照", "拍摄", "茄子", "cheese", "开始", "开始拍照")
    
    // 触发方式：true为模拟音量键，false为模拟点击
    private var useVolumeKey = false

    companion object {
        private const val TAG = "VoiceCameraService"
//        private const val ACTION_TAKE_PICTURE = 1
        
        // 用于存储服务实例的静态变量
        var instance: VoiceCameraService? = null
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        initVibrator()
        Log.d(TAG, "服务已创建")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "服务已连接")
        initSpeechRecognizer()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        // 监听窗口状态变化
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            
            val packageName = event.packageName?.toString() ?: return
            
            // 检查是否是相机应用
            if (isCameraApp(packageName)) {
                if (!isCameraActive) {
                    // 进入相机应用
                    onCameraAppStarted()
                }
            } else {
                if (isCameraActive) {
                    // 退出相机应用
                    onCameraAppStopped()
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "服务被中断")
    }

    override fun onDestroy() {
        super.onDestroy()
        stopListening()
        speechRecognizer?.destroy()
        instance = null
        Log.d(TAG, "服务已销毁")
    }

    /**
     * 初始化语音识别器
     */
    private fun initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Log.w(TAG, "设备不支持语音识别")
            return
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d(TAG, "准备就绪，可以开始说话")
                isListening = true
            }

            override fun onBeginningOfSpeech() {
                Log.d(TAG, "开始语音输入")
            }

            override fun onRmsChanged(rmsdB: Float) {
                // 可以用来显示音量指示
            }

            override fun onBufferReceived(buffer: ByteArray?) {
            }

            override fun onEndOfSpeech() {
                Log.d(TAG, "语音输入结束")
                isListening = false
            }

            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "音频错误"
                    SpeechRecognizer.ERROR_CLIENT -> "客户端错误"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "权限不足"
                    SpeechRecognizer.ERROR_NETWORK -> "网络错误"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "网络超时"
                    SpeechRecognizer.ERROR_NO_MATCH -> "未匹配到结果"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "识别器忙碌"
                    SpeechRecognizer.ERROR_SERVER -> "服务器错误"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "无语音输入"
                    else -> "未知错误"
                }
                Log.w(TAG, "识别错误: $errorMessage (code: $error)")
                isListening = false
                
                // 继续监听
                if (isCameraActive) {
                    startListening()
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                handleRecognitionResults(matches)
                
                // 继续监听
                if (isCameraActive) {
                    startListening()
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                Log.d(TAG, "部分结果: $matches")
            }

            override fun onEvent(eventType: Int, params: Bundle?) {
            }
        })
    }

    /**
     * 处理识别结果
     */
    private fun handleRecognitionResults(results: List<String>?) {
        if (results.isNullOrEmpty()) return
        
        for (result in results) {
            val lowerResult = result.lowercase(Locale.getDefault())
            for (keyword in triggerKeywords) {
                if (lowerResult.contains(keyword.lowercase(Locale.getDefault()))) {
                    Log.i(TAG, "识别到触发词: $keyword, 原始结果: $result")
                    takePicture()
                    return
                }
            }
        }
    }

    /**
     * 开始语音监听
     */
    private fun startListening() {
        if (speechRecognizer == null || isListening) return
        
        // 检查音频焦点
        if (audioManager?.mode == AudioManager.MODE_IN_COMMUNICATION) {
            Log.w(TAG, "音频正在通话中，暂停监听")
            return
        }
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // 使用离线识别（如果支持）
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "启动语音识别失败", e)
        }
    }

    /**
     * 停止语音监听
     */
    private fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false
    }

    /**
     * 检查包名是否是相机应用
     */
    private fun isCameraApp(packageName: String): Boolean {
        // 直接匹配已知包名
        if (cameraPackages.contains(packageName)) {
            return true
        }
        
        // 检查是否是相机相关的包名
        val lowerPackageName = packageName.lowercase(Locale.getDefault())
        return lowerPackageName.contains("camera") || 
               lowerPackageName.contains("photo") ||
               lowerPackageName.contains("capture")
    }

    /**
     * 相机应用启动
     */
    private fun onCameraAppStarted() {
        isCameraActive = true
        Log.i(TAG, "检测到相机应用启动")
        
        // 震动反馈
        vibrateShort()
        
        // 开始语音监听
        startListening()
    }

    /**
     * 相机应用停止
     */
    private fun onCameraAppStopped() {
        isCameraActive = false
        Log.i(TAG, "检测到相机应用退出")
        
        // 停止语音监听
        stopListening()
    }

    /**
     * 执行拍照操作
     */
    private fun takePicture() {
        Log.i(TAG, "执行拍照操作，触发方式: ${if (useVolumeKey) "音量键" else "模拟点击"}")
        
        // 震动反馈
        vibrateShort()
        
        if (useVolumeKey) {
            // 模拟音量键按下
            simulateVolumeKey()
        } else {
            // 模拟点击快门按钮
            simulateShutterClick()
        }
    }

    /**
     * 模拟音量键按下
     */
    private fun simulateVolumeKey() {
        TODO()
//        try {
//            // 使用全局手势模拟音量键
//            // 注意：这需要在Android 5.0+上使用GestureDescription
//            // 简化实现：使用sendGlobalAction
//            val result = performGlobalAction(GLOBAL_ACTION_PRESS_VOLUME_DOWN)
//            Log.d(TAG, "模拟音量键按下: $result")
//        } catch (e: Exception) {
//            Log.e(TAG, "模拟音量键失败", e)
//            // 回退到模拟点击
//            simulateShutterClick()
//        }
    }

    /**
     * 模拟点击快门按钮
     */
    private fun simulateShutterClick() {
        try {
            // 获取当前窗口的根节点
            val rootNode = rootInActiveWindow ?: return
            
            // 查找快门按钮
            val shutterButton = findShutterButton(rootNode)
            
            if (shutterButton != null) {
                shutterButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                Log.d(TAG, "已点击快门按钮")
            } else {
                // 如果找不到按钮，尝试使用手势模拟点击屏幕中央（通常是快门位置）
                Log.w(TAG, "未找到快门按钮，尝试手势点击")
                simulateTapAtCenter()
            }
            
            rootNode.recycle()
        } catch (e: Exception) {
            Log.e(TAG, "模拟点击失败", e)
        }
    }

    /**
     * 查找快门按钮
     */
    private fun findShutterButton(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        // 检查当前节点是否是快门按钮
        val contentDescription = node.contentDescription?.toString()?.lowercase(Locale.getDefault()) ?: ""
        val text = node.text?.toString()?.lowercase(Locale.getDefault()) ?: ""
        
        val isShutterButton = contentDescription.contains("shutter") ||
                             contentDescription.contains("capture") ||
                             contentDescription.contains("take photo") ||
                             contentDescription.contains("拍照") ||
                             contentDescription.contains("快门") ||
                             text.contains("shutter") ||
                             text.contains("capture") ||
                             text.contains("拍照")
        
        if (isShutterButton && node.isClickable) {
            return node
        }
        
        if (node.isClickable && (contentDescription.contains("button") || text.contains("button"))) {
            Log.w(TAG,"TODO: 这可能是一个按钮，进一步检查")
            // 在实际应用中可能需要更复杂的逻辑
        }
        
        // 递归遍历子节点
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val result = findShutterButton(child)
            if (result != null) {
                return result
            }
            child.recycle()
        }
        
        return null
    }

    /**
     * 模拟点击屏幕中央（通常是快门位置）
     */
    private fun simulateTapAtCenter() {
        try {
            val displayMetrics = resources.displayMetrics
            val screenWidth = displayMetrics.widthPixels
            val screenHeight = displayMetrics.heightPixels
            
            // 假设快门按钮在屏幕底部中央
            val x = screenWidth / 2f
            val y = screenHeight * 0.85f
            
            // 创建手势路径
            val path = android.graphics.Path().apply {
                moveTo(x, y)
            }
            
            val builder = GestureDescription.Builder()
            val gestureDescription = builder
                .addStroke(GestureDescription.StrokeDescription(
                    path, 0, 100
                ))
                .build()
            
            dispatchGesture(gestureDescription, null, null)
            Log.d(TAG, "已发送点击手势到 ($x, $y)")
        } catch (e: Exception) {
            Log.e(TAG, "手势模拟失败", e)
        }
    }

    /**
     * 初始化震动器
     */
    private fun initVibrator() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
    }

    /**
     * 短震动反馈
     */
    private fun vibrateShort() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(50)
            }
        } catch (e: Exception) {
            Log.w(TAG, "震动失败", e)
        }
    }

    /**
     * 获取当前服务状态
     */
//    fun isServiceActive(): Boolean = isCameraActive && isListening
    
    /**
     * 获取识别的触发词列表
     */
//    fun getTriggerKeywords(): List<String> = triggerKeywords
    
    /**
     * 设置触发方式
     */
    fun setTriggerMethod(useVolume: Boolean) {
        useVolumeKey = useVolume
    }
}
