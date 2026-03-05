package com.voicecam.assistant.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.voicecam.assistant.R
import androidx.core.content.edit
import androidx.recyclerview.widget.RecyclerView

/**
 * 引导界面活动
 * 首次启动时展示功能介绍
 */
class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var btnNext: MaterialButton
    private lateinit var btnSkip: MaterialButton
    private lateinit var indicators: List<View>
    
    private val pages = listOf(
        OnboardingPage(
            R.string.onboarding_title_1,
            R.string.onboarding_desc_1,
            android.R.drawable.ic_menu_camera
        ),
        OnboardingPage(
            R.string.onboarding_title_2,
            R.string.onboarding_desc_2,
            android.R.drawable.ic_menu_view
        ),
        OnboardingPage(
            R.string.onboarding_title_3,
            R.string.onboarding_desc_3,
            android.R.drawable.ic_lock_lock
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)
        
        initViews()
        setupViewPager()
        setupListeners()
    }

    /**
     * 初始化视图组件
     */
    private fun initViews() {
        viewPager = findViewById(R.id.view_pager)
        btnNext = findViewById(R.id.btn_next)
        btnSkip = findViewById(R.id.btn_skip)
        
        indicators = listOf(
            findViewById(R.id.indicator_1),
            findViewById(R.id.indicator_2),
            findViewById(R.id.indicator_3)
        )
    }

    /**
     * 设置ViewPager
     */
    private fun setupViewPager() {
        viewPager.adapter = OnboardingPagerAdapter(pages)
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateIndicators(position)
                updateButtonText(position)
            }
        })
    }

    /**
     * 设置点击事件监听器
     */
    private fun setupListeners() {
        btnNext.setOnClickListener {
            val currentItem = viewPager.currentItem
            if (currentItem < pages.size - 1) {
                viewPager.currentItem = currentItem + 1
            } else {
                finishOnboarding()
            }
        }
        
        btnSkip.setOnClickListener {
            finishOnboarding()
        }
    }

    /**
     * 更新页面指示器
     */
    private fun updateIndicators(position: Int) {
        indicators.forEachIndexed { index, view ->
            val drawableRes = if (index == position) {
                R.drawable.bg_indicator_active
            } else {
                R.drawable.bg_indicator_inactive
            }
            view.background = ContextCompat.getDrawable(this, drawableRes)
        }
    }

    /**
     * 更新按钮文字
     */
    private fun updateButtonText(position: Int) {
        if (position == pages.size - 1) {
            btnNext.text = getString(R.string.btn_finish)
            btnSkip.visibility = View.INVISIBLE
        } else {
            btnNext.text = getString(R.string.btn_next)
            btnSkip.visibility = View.VISIBLE
        }
    }

    /**
     * 完成引导流程
     */
    private fun finishOnboarding() {
        // 保存引导完成标志
        getSharedPreferences("voice_cam_settings", MODE_PRIVATE)
            .edit {
                putBoolean("onboarding_completed", true)
            }
        
        // 跳转到主界面
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    /**
     * 引导页面数据类
     */
    data class OnboardingPage(
        val titleRes: Int,
        val descriptionRes: Int,
        val iconRes: Int
    )

    /**
     * ViewPager适配器
     */
    inner class OnboardingPagerAdapter(
        private val pages: List<OnboardingPage>
    ) : RecyclerView.Adapter<OnboardingPagerAdapter.PageViewHolder>() {

        // ViewHolder to hold references to item views
        inner class PageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val ivIcon: ImageView = itemView.findViewById(R.id.iv_icon)
            private val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
            private val tvDescription: TextView = itemView.findViewById(R.id.tv_description)

            // Bind data to the views
            fun bind(page: OnboardingPage) {
                ivIcon.setImageResource(page.iconRes)
                tvTitle.setText(page.titleRes)
                tvDescription.setText(page.descriptionRes)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
            // Inflate the layout for each page
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_onboarding_page, parent, false)
            return PageViewHolder(view)
        }

        override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
            // Bind the data for the current page
            holder.bind(pages[position])
        }

        override fun getItemCount(): Int {
            // Return the total number of pages
            return pages.size
        }
    }
}
