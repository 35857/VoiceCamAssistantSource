package com.voicecam.assistant.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.voicecam.assistant.R
import com.voicecam.assistant.service.VoiceCameraService

/**
 * 主界面活动
 * 负责显示应用状态和引导用户开启服务
 */
class MainActivity : AppCompatActivity() {

    private lateinit var tvServiceStatus: TextView
    private lateinit var viewStatusIndicator: View
    private lateinit var btnEnableService: MaterialButton
    private lateinit var btnTest: MaterialButton
    private lateinit var btnSettings: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        initViews()
        setupListeners()
        updateServiceStatus()
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
    }

    /**
     * 初始化视图组件
     */
    private fun initViews() {
        tvServiceStatus = findViewById(R.id.tv_service_status)
        viewStatusIndicator = findViewById(R.id.view_status_indicator)
        btnEnableService = findViewById(R.id.btn_enable_service)
        btnTest = findViewById(R.id.btn_test)
        btnSettings = findViewById(R.id.btn_settings)
    }

    /**
     * 设置点击事件监听器
     */
    private fun setupListeners() {
        // 开启服务按钮
        btnEnableService.setOnClickListener {
            if (isServiceEnabled()) {
                // 服务已开启，弹出设置界面
                openAccessibilitySettings()
            } else {
                // 引导用户开启服务
                guideToEnableService()
            }
        }

        // 测试按钮
        btnTest.setOnClickListener {
            testVoiceRecognition()
        }

        // 设置按钮
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    /**
     * 更新服务状态显示
     */
    private fun updateServiceStatus() {
        val isEnabled = isServiceEnabled()
        
        if (isEnabled) {
            tvServiceStatus.text = getString(R.string.service_enabled)
            tvServiceStatus.setTextColor(ContextCompat.getColor(this, R.color.primary))
            viewStatusIndicator.background.setTint(ContextCompat.getColor(this, R.color.primary))
            btnEnableService.text = "重新设置"
        } else {
            tvServiceStatus.text = getString(R.string.service_disabled)
            tvServiceStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            viewStatusIndicator.background.setTint(ContextCompat.getColor(this, R.color.error))
            btnEnableService.text = getString(R.string.btn_enable_service)
        }
    }

    /**
     * 检查无障碍服务是否已开启
     */
    private fun isServiceEnabled(): Boolean {
        val accessibilityManager = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = accessibilityManager.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        
        return enabledServices.any { serviceInfo ->
            serviceInfo.resolveInfo.serviceInfo.packageName == packageName &&
            serviceInfo.resolveInfo.serviceInfo.name == VoiceCameraService::class.java.name
        }
    }

    /**
     * 引导用户开启服务
     */
    private fun guideToEnableService() {
        // 检查麦克风权限
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) 
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            // 请求麦克风权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), REQUEST_CODE_MICROPHONE)
            } else {
                openAccessibilitySettings()
            }
            return
        }
        
        openAccessibilitySettings()
    }

    /**
     * 打开无障碍服务设置页面
     */
    private fun openAccessibilitySettings() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            Toast.makeText(this, R.string.accessibility_permission_tip, Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "无法打开设置页面", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 测试语音识别功能
     */
    private fun testVoiceRecognition() {
        if (!isServiceEnabled()) {
            Toast.makeText(this, R.string.accessibility_permission_tip, Toast.LENGTH_SHORT).show()
            return
        }
        
        // 显示测试提示
        Toast.makeText(this, "请说出\"拍照\"测试语音识别", Toast.LENGTH_SHORT).show()
        
        // 可以在这里启动语音识别测试
        // 实际实现时可以通过广播或服务触发测试模式
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == REQUEST_CODE_MICROPHONE) {
            if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                // 权限已授予，打开无障碍设置
                openAccessibilitySettings()
            } else {
                Toast.makeText(this, R.string.microphone_permission_tip, Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_MICROPHONE = 1001
    }
}
