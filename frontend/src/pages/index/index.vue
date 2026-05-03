<template>
  <view class="index-page">
    <view class="header-section">
      <view class="title-area">
        <text class="main-title">智能汉字笔顺教练</text>
        <text class="sub-title">AI驱动的汉字书写学习助手</text>
      </view>
      
      <view class="stats-cards">
        <view class="stat-card">
          <text class="stat-number">{{ totalStrokes }}</text>
          <text class="stat-label">练习笔画</text>
        </view>
        <view class="stat-card">
          <text class="stat-number">{{ correctRate }}%</text>
          <text class="stat-label">正确率</text>
        </view>
        <view class="stat-card">
          <text class="stat-number">{{ streakDays }}</text>
          <text class="stat-label">连续打卡</text>
        </view>
      </view>
    </view>
    
    <view class="quick-actions">
      <view class="action-card primary" @click="goToPractice">
        <view class="action-icon">✍️</view>
        <view class="action-content">
          <text class="action-title">开始练字</text>
          <text class="action-desc">选择汉字，开始书写练习</text>
        </view>
        <view class="action-arrow">›</view>
      </view>
      
      <view class="action-card secondary" @click="goToDictionary">
        <view class="action-icon">📚</view>
        <view class="action-content">
          <text class="action-title">汉字字典</text>
          <text class="action-desc">查看汉字笔顺示范</text>
        </view>
        <view class="action-arrow">›</view>
      </view>
    </view>
    
    <view class="feature-section">
      <view class="section-header">
        <text class="section-title">核心功能</text>
      </view>
      
      <view class="feature-grid">
        <view class="feature-item">
          <view class="feature-icon">🎯</view>
          <text class="feature-title">实时识别</text>
          <text class="feature-desc">基于HMM和DTW算法，实时分析书写笔顺</text>
        </view>
        
        <view class="feature-item">
          <view class="feature-icon">📝</view>
          <text class="feature-title">逐笔反馈</text>
          <text class="feature-desc">对每一笔进行详细分析，指出问题所在</text>
        </view>
        
        <view class="feature-item">
          <view class="feature-icon">📊</view>
          <text class="feature-title">学习报告</text>
          <text class="feature-desc">记录学习进度，生成个人学习报告</text>
        </view>
        
        <view class="feature-item">
          <view class="feature-icon">🧠</view>
          <text class="feature-title">智能优化</text>
          <text class="feature-desc">主动学习机制，模型持续优化升级</text>
        </view>
      </view>
    </view>
    
    <view class="recommend-section" v-if="recommendedChars.length > 0">
      <view class="section-header">
        <text class="section-title">推荐练习</text>
        <text class="section-more" @click="goToDictionary">更多 ›</text>
      </view>
      
      <view class="char-grid">
        <view 
          class="char-item" 
          v-for="char in recommendedChars" 
          :key="char"
          @click="practiceCharacter(char)"
        >
          <text class="char-text">{{ char }}</text>
        </view>
      </view>
    </view>
    
    <view class="about-section">
      <view class="section-header">
        <text class="section-title">关于系统</text>
      </view>
      
      <view class="about-content">
        <text class="about-text">
          本系统采用先进的隐马尔可夫模型(HMM)与动态时间规整(DTW)算法，
          结合主动学习机制，能够智能识别用户手写汉字的笔顺问题，
          提供精准的逐笔反馈和动态示范，帮助用户掌握正确的汉字书写方法。
        </text>
      </view>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, onMounted } from 'vue'

export default defineComponent({
  name: 'IndexPage',
  setup() {
    const totalStrokes = ref(0)
    const correctRate = ref(0)
    const streakDays = ref(0)
    
    const recommendedChars = ref(['一', '二', '三', '十', '人', '大'])
    
    onMounted(() => {
      loadUserStats()
    })
    
    const loadUserStats = () => {
      const saved = uni.getStorageSync('userStats')
      if (saved) {
        totalStrokes.value = saved.totalStrokes || 0
        correctRate.value = saved.correctRate || 0
        streakDays.value = saved.streakDays || 0
      }
    }
    
    const goToPractice = () => {
      uni.switchTab({
        url: '/pages/practice/practice'
      })
    }
    
    const goToDictionary = () => {
      uni.switchTab({
        url: '/pages/dictionary/dictionary'
      })
    }
    
    const practiceCharacter = (char: string) => {
      uni.setStorageSync('selectedCharacter', char)
      uni.switchTab({
        url: '/pages/practice/practice'
      })
    }
    
    return {
      totalStrokes,
      correctRate,
      streakDays,
      recommendedChars,
      goToPractice,
      goToDictionary,
      practiceCharacter
    }
  }
})
</script>

<style scoped lang="scss">
.index-page {
  min-height: 100vh;
  background-color: #F5F5F5;
  padding-bottom: 40rpx;
}

.header-section {
  background: linear-gradient(135deg, #4A90D9 0%, #357ABD 100%);
  padding: 60rpx 30rpx 40rpx;
  border-radius: 0 0 40rpx 40rpx;
}

.title-area {
  text-align: center;
  margin-bottom: 40rpx;
}

.main-title {
  display: block;
  font-size: 40rpx;
  font-weight: bold;
  color: #FFFFFF;
  margin-bottom: 10rpx;
}

.sub-title {
  display: block;
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.8);
}

.stats-cards {
  display: flex;
  justify-content: space-around;
}

.stat-card {
  background-color: rgba(255, 255, 255, 0.15);
  border-radius: 16rpx;
  padding: 20rpx 30rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  backdrop-filter: blur(10rpx);
}

.stat-number {
  font-size: 40rpx;
  font-weight: bold;
  color: #FFFFFF;
}

.stat-label {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.8);
  margin-top: 8rpx;
}

.quick-actions {
  padding: 30rpx 20rpx;
}

.action-card {
  display: flex;
  align-items: center;
  padding: 30rpx;
  border-radius: 20rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.05);
}

.action-card.primary {
  background: linear-gradient(135deg, #4A90D9 0%, #5BA3EC 100%);
}

.action-card.secondary {
  background-color: #FFFFFF;
}

.action-icon {
  font-size: 60rpx;
  margin-right: 24rpx;
}

.action-content {
  flex: 1;
}

.action-title {
  display: block;
  font-size: 32rpx;
  font-weight: 500;
  margin-bottom: 6rpx;
  
  .action-card.primary & {
    color: #FFFFFF;
  }
  
  .action-card.secondary & {
    color: #333333;
  }
}

.action-desc {
  display: block;
  font-size: 24rpx;
  
  .action-card.primary & {
    color: rgba(255, 255, 255, 0.8);
  }
  
  .action-card.secondary & {
    color: #999999;
  }
}

.action-arrow {
  font-size: 36rpx;
  
  .action-card.primary & {
    color: rgba(255, 255, 255, 0.6);
  }
  
  .action-card.secondary & {
    color: #CCCCCC;
  }
}

.feature-section {
  padding: 20rpx;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
  padding: 0 10rpx;
}

.section-title {
  font-size: 32rpx;
  font-weight: 500;
  color: #333333;
}

.section-more {
  font-size: 26rpx;
  color: #4A90D9;
}

.feature-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
}

.feature-item {
  width: calc(50% - 10rpx);
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 30rpx;
  box-sizing: border-box;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.feature-icon {
  font-size: 48rpx;
  margin-bottom: 16rpx;
}

.feature-title {
  display: block;
  font-size: 28rpx;
  font-weight: 500;
  color: #333333;
  margin-bottom: 8rpx;
}

.feature-desc {
  display: block;
  font-size: 24rpx;
  color: #999999;
  line-height: 1.5;
}

.recommend-section {
  padding: 20rpx;
}

.char-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
}

.char-item {
  width: calc((100% - 100rpx) / 6);
  aspect-ratio: 1;
  background-color: #FFFFFF;
  border-radius: 12rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.char-item:active {
  background-color: #F0F0F0;
}

.char-text {
  font-size: 40rpx;
  font-weight: 500;
  color: #333333;
}

.about-section {
  padding: 20rpx;
  margin-top: 20rpx;
}

.about-content {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 30rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.about-text {
  font-size: 26rpx;
  color: #666666;
  line-height: 1.8;
}
</style>
