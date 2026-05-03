<template>
  <view class="result-page">
    <view class="result-header" :class="resultStatus">
      <view class="result-icon">
        <text class="icon-text">{{ resultIcon }}</text>
      </view>
      <view class="result-title">{{ resultTitle }}</view>
      <view class="result-message">{{ result?.message }}</view>
    </view>
    
    <view class="confidence-section" v-if="result">
      <view class="section-title">整体评估</view>
      <view class="confidence-card">
        <view class="confidence-score">
          <text class="score-value">{{ (result.overallConfidence * 100).toFixed(1) }}</text>
          <text class="score-unit">分</text>
        </view>
        <view class="confidence-bar">
          <view 
            class="confidence-fill" 
            :style="{ width: (result.overallConfidence * 100) + '%', backgroundColor: barColor }"
          ></view>
        </view>
        <view class="confidence-label">{{ confidenceLabel }}</view>
      </view>
      
      <view class="review-notice" v-if="result.needsReview">
        <text class="review-icon">ℹ️</text>
        <text class="review-text">本次书写置信度较低，已提交教师端审核，将用于优化模型</text>
      </view>
    </view>
    
    <view class="strokes-section" v-if="result?.feedbacks?.length">
      <view class="section-title">逐笔反馈</view>
      
      <view class="stroke-item" v-for="(feedback, index) in result.feedbacks" :key="index">
        <view class="stroke-header">
          <view class="stroke-number" :class="feedback.correct ? 'correct' : 'incorrect'">
            {{ index + 1 }}
          </view>
          <view class="stroke-status">
            <text class="status-text" :class="feedback.correct ? 'correct' : 'incorrect'">
              {{ feedback.correct ? '正确' : feedback.errorType }}
            </text>
          </view>
        </view>
        
        <view class="stroke-detail">
          <view class="detail-item" v-if="feedback.expectedDirection">
            <text class="detail-label">标准笔向:</text>
            <text class="detail-value">{{ feedback.expectedDirection }}</text>
          </view>
          <view class="detail-item" v-if="feedback.actualDirection">
            <text class="detail-label">实际笔向:</text>
            <text class="detail-value">{{ feedback.actualDirection }}</text>
          </view>
          <view class="detail-item">
            <text class="detail-label">相似度:</text>
            <text class="detail-value" :class="feedback.similarityScore > 0.6 ? 'high' : 'low'">
              {{ (feedback.similarityScore * 100).toFixed(0) }}%
            </text>
          </view>
        </view>
        
        <view class="stroke-suggestion" v-if="!feedback.correct && feedback.suggestion">
          <text class="suggestion-icon">💡</text>
          <text class="suggestion-text">{{ feedback.suggestion }}</text>
        </view>
      </view>
    </view>
    
    <view class="comparison-section" v-if="result?.standardOrder?.length">
      <view class="section-title">笔顺对比</view>
      <view class="comparison-table">
        <view class="comparison-row header">
          <text class="comparison-cell">笔画</text>
          <text class="comparison-cell">标准</text>
          <text class="comparison-cell">实际</text>
        </view>
        <view class="comparison-row" v-for="(dir, index) in result.standardOrder" :key="index">
          <text class="comparison-cell">{{ index + 1 }}</text>
          <text class="comparison-cell standard">{{ dir }}</text>
          <text 
            class="comparison-cell" 
            :class="result.userOrder[index] === dir ? 'match' : 'mismatch'"
          >
            {{ result.userOrder[index] || '-' }}
          </text>
        </view>
      </view>
    </view>
    
    <view class="action-buttons">
      <view class="action-btn retry-btn" @click="onRetry">
        <text class="btn-text">再练一次</text>
      </view>
      <view class="action-btn next-btn" @click="onNext">
        <text class="btn-text">下一个字</text>
      </view>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, computed, onMounted } from 'vue'

interface StrokeFeedback {
  strokeIndex: number
  correct: boolean
  errorType: string
  confidence: number
  expectedDirection: string
  actualDirection: string
  suggestion: string
  similarityScore: number
}

interface RecognitionResult {
  character: string
  success: boolean
  overallConfidence: number
  needsReview: boolean
  feedbacks: StrokeFeedback[]
  standardOrder: string[]
  userOrder: string[]
  demonstration: any[]
  message: string
}

export default defineComponent({
  name: 'ResultPage',
  setup() {
    const result = ref<RecognitionResult | null>(null)
    
    const resultStatus = computed(() => {
      if (!result.value) return 'neutral'
      const allCorrect = result.value.feedbacks?.every(f => f.correct)
      if (allCorrect) return 'success'
      if (result.value.overallConfidence > 0.5) return 'warning'
      return 'error'
    })
    
    const resultIcon = computed(() => {
      switch (resultStatus.value) {
        case 'success': return '✓'
        case 'warning': return '⚠'
        case 'error': return '✗'
        default: return '?'
      }
    })
    
    const resultTitle = computed(() => {
      switch (resultStatus.value) {
        case 'success': return '太棒了！'
        case 'warning': return '继续加油'
        case 'error': return '需要改进'
        default: return '评估结果'
      }
    })
    
    const barColor = computed(() => {
      if (!result.value) return '#999999'
      const conf = result.value.overallConfidence
      if (conf >= 0.8) return '#4CD964'
      if (conf >= 0.5) return '#FF9500'
      return '#FF3B30'
    })
    
    const confidenceLabel = computed(() => {
      if (!result.value) return ''
      const conf = result.value.overallConfidence
      if (conf >= 0.8) return '优秀'
      if (conf >= 0.6) return '良好'
      if (conf >= 0.4) return '及格'
      return '需要练习'
    })
    
    onMounted(() => {
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      const options = currentPage.options as any
      
      if (options.data) {
        try {
          result.value = JSON.parse(decodeURIComponent(options.data))
          console.log('识别结果:', result.value)
        } catch (e) {
          console.error('解析结果数据失败:', e)
        }
      }
    })
    
    const onRetry = () => {
      uni.navigateBack()
    }
    
    const onNext = () => {
      uni.switchTab({
        url: '/pages/dictionary/dictionary'
      })
    }
    
    return {
      result,
      resultStatus,
      resultIcon,
      resultTitle,
      barColor,
      confidenceLabel,
      onRetry,
      onNext
    }
  }
})
</script>

<style scoped lang="scss">
.result-page {
  min-height: 100vh;
  background-color: #F5F5F5;
  padding-bottom: 180rpx;
}

.result-header {
  padding: 60rpx 40rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  
  &.success {
    background: linear-gradient(135deg, #4CD964 0%, #2E8B57 100%);
  }
  
  &.warning {
    background: linear-gradient(135deg, #FF9500 0%, #E67E22 100%);
  }
  
  &.error {
    background: linear-gradient(135deg, #FF3B30 0%, #C0392B 100%);
  }
  
  &.neutral {
    background: linear-gradient(135deg, #4A90D9 0%, #357ABD 100%);
  }
}

.result-icon {
  width: 120rpx;
  height: 120rpx;
  background-color: rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20rpx;
}

.icon-text {
  font-size: 60rpx;
  color: #FFFFFF;
}

.result-title {
  font-size: 40rpx;
  font-weight: bold;
  color: #FFFFFF;
  margin-bottom: 10rpx;
}

.result-message {
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.8);
}

.confidence-section {
  margin: 30rpx 20rpx;
}

.section-title {
  font-size: 30rpx;
  font-weight: 500;
  color: #333333;
  margin-bottom: 20rpx;
  padding-left: 10rpx;
  border-left: 6rpx solid #4A90D9;
}

.confidence-card {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 30rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.confidence-score {
  text-align: center;
  margin-bottom: 20rpx;
}

.score-value {
  font-size: 64rpx;
  font-weight: bold;
  color: #333333;
}

.score-unit {
  font-size: 28rpx;
  color: #666666;
}

.confidence-bar {
  height: 16rpx;
  background-color: #F0F0F0;
  border-radius: 8rpx;
  overflow: hidden;
  margin-bottom: 15rpx;
}

.confidence-fill {
  height: 100%;
  border-radius: 8rpx;
  transition: width 0.5s ease;
}

.confidence-label {
  text-align: center;
  font-size: 28rpx;
  color: #666666;
}

.review-notice {
  background-color: #FFF8DC;
  border-radius: 12rpx;
  padding: 20rpx;
  margin-top: 20rpx;
  display: flex;
  align-items: flex-start;
}

.review-icon {
  font-size: 28rpx;
  margin-right: 10rpx;
}

.review-text {
  flex: 1;
  font-size: 26rpx;
  color: #8B7500;
  line-height: 1.6;
}

.strokes-section {
  margin: 30rpx 20rpx;
}

.stroke-item {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 25rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.stroke-header {
  display: flex;
  align-items: center;
  margin-bottom: 15rpx;
}

.stroke-number {
  width: 50rpx;
  height: 50rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26rpx;
  font-weight: bold;
  margin-right: 15rpx;
  
  &.correct {
    background-color: #E8F8E8;
    color: #4CD964;
  }
  
  &.incorrect {
    background-color: #FFE8E8;
    color: #FF3B30;
  }
}

.stroke-status {
  flex: 1;
}

.status-text {
  font-size: 28rpx;
  font-weight: 500;
  
  &.correct {
    color: #4CD964;
  }
  
  &.incorrect {
    color: #FF3B30;
  }
}

.stroke-detail {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
  margin-bottom: 15rpx;
}

.detail-item {
  display: flex;
  align-items: center;
}

.detail-label {
  font-size: 26rpx;
  color: #999999;
  margin-right: 8rpx;
}

.detail-value {
  font-size: 26rpx;
  color: #333333;
  
  &.high {
    color: #4CD964;
  }
  
  &.low {
    color: #FF3B30;
  }
}

.stroke-suggestion {
  background-color: #F5F5F5;
  border-radius: 8rpx;
  padding: 15rpx;
  display: flex;
  align-items: flex-start;
}

.suggestion-icon {
  font-size: 24rpx;
  margin-right: 10rpx;
}

.suggestion-text {
  flex: 1;
  font-size: 26rpx;
  color: #666666;
  line-height: 1.5;
}

.comparison-section {
  margin: 30rpx 20rpx;
}

.comparison-table {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  overflow: hidden;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.comparison-row {
  display: flex;
  border-bottom: 1rpx solid #F0F0F0;
  
  &:last-child {
    border-bottom: none;
  }
  
  &.header {
    background-color: #F8F8F8;
  }
}

.comparison-cell {
  flex: 1;
  padding: 20rpx;
  text-align: center;
  font-size: 26rpx;
  
  &.standard {
    color: #4A90D9;
  }
  
  &.match {
    color: #4CD964;
  }
  
  &.mismatch {
    color: #FF3B30;
  }
}

.header .comparison-cell {
  font-weight: 500;
  color: #666666;
}

.action-buttons {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 20rpx;
  background-color: #FFFFFF;
  display: flex;
  gap: 20rpx;
  box-shadow: 0 -2rpx 10rpx rgba(0, 0, 0, 0.05);
}

.action-btn {
  flex: 1;
  padding: 28rpx;
  border-radius: 12rpx;
  text-align: center;
}

.retry-btn {
  background-color: #F5F5F5;
  
  .btn-text {
    color: #666666;
  }
}

.next-btn {
  background: linear-gradient(135deg, #4A90D9 0%, #357ABD 100%);
  
  .btn-text {
    color: #FFFFFF;
  }
}

.btn-text {
  font-size: 30rpx;
  font-weight: 500;
}
</style>
