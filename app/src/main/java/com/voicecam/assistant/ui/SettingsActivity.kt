package com.voicecam.assistant.ui

import android.os.Bundle
import android.widget.ImageButton
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.ChipGroup
import com.google.android.material.slider.Slider
import com.google.android.material.switchmaterial.SwitchMaterial
import com.voicecam.assistant.R
import androidx.core.content.edit

/**
 * 设置界面活动
 * 允许用户配置触发关键词、触发方式、灵敏度等参数
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var chipGroupKeywords: ChipGroup
    private lateinit var radioGroupTrigger: RadioGroup
    private lateinit var radioVolumeKey: RadioButton
    private lateinit var radioScreenTap: RadioButton
    private lateinit var sliderSensitivity: Slider
    private lateinit var switchVibration: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        
        initViews()
        setupListeners()
        loadSettings()
    }

    /**
     * 初始化视图组件
     */
    private fun initViews() {
        btnBack = findViewById(R.id.btn_back)
        chipGroupKeywords = findViewById(R.id.chip_group_keywords)
        radioGroupTrigger = findViewById(R.id.radio_group_trigger)
        radioVolumeKey = findViewById(R.id.radio_volume_key)
        radioScreenTap = findViewById(R.id.radio_screen_tap)
        sliderSensitivity = findViewById(R.id.slider_sensitivity)
        switchVibration = findViewById(R.id.switch_vibration)
    }

    /**
     * 设置点击事件监听器
     */
    private fun setupListeners() {
        // 返回按钮
        btnBack.setOnClickListener {
            finish()
        }

        // 触发方式选择
        radioGroupTrigger.setOnCheckedChangeListener { _, checkedId ->
            val useVolumeKey = checkedId == R.id.radio_volume_key
            saveTriggerMethod(useVolumeKey)
        }

        // 灵敏度滑块
        sliderSensitivity.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                saveSensitivity(value.toInt())
            }
        }

        // 震动开关
        switchVibration.setOnCheckedChangeListener { _, isChecked ->
            saveVibrationEnabled(isChecked)
        }
    }

    /**
     * 加载保存的设置
     */
    private fun loadSettings() {
        val prefs = getSharedPreferences("voice_cam_settings", MODE_PRIVATE)
        
        // 加载触发方式
        val useVolumeKey = prefs.getBoolean("use_volume_key", true)
        if (useVolumeKey) {
            radioVolumeKey.isChecked = true
        } else {
            radioScreenTap.isChecked = true
        }
        
        // 加载灵敏度
        val sensitivity = prefs.getInt("sensitivity", 2)
        sliderSensitivity.value = sensitivity.toFloat()
        
        // 加载震动设置
        val vibrationEnabled = prefs.getBoolean("vibration_enabled", true)
        switchVibration.isChecked = vibrationEnabled
    }

    /**
     * 保存触发方式设置
     */
    private fun saveTriggerMethod(useVolumeKey: Boolean) {
        val prefs = getSharedPreferences("voice_cam_settings", MODE_PRIVATE)
        prefs.edit { putBoolean("use_volume_key", useVolumeKey) }
        
        // 通知服务更新设置
        notifyServiceSettingsChanged()
    }

    /**
     * 保存灵敏度设置
     */
    private fun saveSensitivity(sensitivity: Int) {
        val prefs = getSharedPreferences("voice_cam_settings", MODE_PRIVATE)
        prefs.edit { putInt("sensitivity", sensitivity) }
    }

    /**
     * 保存震动开关设置
     */
    private fun saveVibrationEnabled(enabled: Boolean) {
        val prefs = getSharedPreferences("voice_cam_settings", MODE_PRIVATE)
        prefs.edit { putBoolean("vibration_enabled", enabled) }
    }

    /**
     * 通知服务设置已更改
     */
    private fun notifyServiceSettingsChanged() {
        // 可以通过广播或静态变量通知服务
        com.voicecam.assistant.service.VoiceCameraService.instance?.let { service ->
            val prefs = getSharedPreferences("voice_cam_settings", MODE_PRIVATE)
            val useVolumeKey = prefs.getBoolean("use_volume_key", true)
            service.setTriggerMethod(useVolumeKey)
        }
    }
}
