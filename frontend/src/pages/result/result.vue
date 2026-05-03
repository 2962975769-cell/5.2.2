<template>
  <view class="result-page">
    <view class="result-header" :class="resultStatus">
      <view class="result-icon">
        <text class="icon-text">{{ resultIcon }}</text>
      </view>
      <view class="result-title">{{ resultTitle }}</view>
      <view class="result-message">{{ result?.message || overallErrorDescription }}</view>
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
      
      <view class="error-summary" v-if="hasAnyErrors">
        <view class="error-tag" v-if="highlightSummary?.hasOrderErrors">
          <text class="error-icon">🔄</text>
          <text class="error-text">笔顺问题</text>
        </view>
        <view class="error-tag" v-if="highlightSummary?.hasDirectionErrors">
          <text class="error-icon">↗</text>
          <text class="error-text">笔向问题</text>
        </view>
        <view class="error-tag" v-if="highlightSummary?.hasPositionErrors">
          <text class="error-icon">📍</text>
          <text class="error-text">位置问题</text>
        </view>
        <view class="error-tag" v-if="highlightSummary?.hasMissingStrokes">
          <text class="error-icon">❓</text>
          <text class="error-text">缺笔</text>
        </view>
        <view class="error-tag" v-if="highlightSummary?.hasExtraStrokes">
          <text class="error-icon">➕</text>
          <text class="error-text">多笔</text>
        </view>
      </view>
      
      <view class="review-notice" v-if="result.needsReview">
        <text class="review-icon">ℹ️</text>
        <text class="review-text">本次书写置信度较低，已提交教师端审核，将用于优化模型</text>
      </view>
    </view>
    
    <view class="highlight-section" v-if="highlightSummary?.allHighlights?.length">
      <view class="section-title">笔画高亮标注</view>
      <view class="highlight-list">
        <view 
          class="highlight-item" 
          v-for="(highlight, index) in highlightSummary.allHighlights" 
          :key="index"
          :class="highlight.type"
        >
          <view class="highlight-indicator" :style="{ backgroundColor: highlight.color }">
            <text class="highlight-order">{{ highlight.displayOrder }}</text>
          </view>
          <view class="highlight-content">
            <text class="highlight-type">{{ getHighlightTypeLabel(highlight.type) }}</text>
            <text class="highlight-text">{{ highlight.displayText }}</text>
          </view>
          <view class="highlight-animation-indicator" v-if="highlight.animation !== 'none'">
            <text class="animation-icon">{{ getAnimationIcon(highlight.animation) }}</text>
          </view>
        </view>
      </view>
    </view>
    
    <view class="enhanced-strokes-section" v-if="enhancedFeedbacks?.length">
      <view class="section-title">详细逐笔反馈</view>
      
      <view class="enhanced-stroke-item" v-for="(feedback, index) in enhancedFeedbacks" :key="index">
        <view class="enhanced-stroke-header">
          <view class="enhanced-stroke-number" :class="feedback.correct ? 'correct' : 'incorrect'" :style="{ backgroundColor: feedback.confidenceColor + '20', color: feedback.confidenceColor }">
            {{ feedback.strokeNumber || (index + 1) }}
          </view>
          <view class="enhanced-stroke-info">
            <view class="enhanced-stroke-status">
              <text class="status-text" :class="feedback.correct ? 'correct' : 'incorrect'">
                {{ feedback.correct ? '✓ 正确' : feedback.errorDisplayName }}
              </text>
              <text class="confidence-badge" :style="{ backgroundColor: feedback.confidenceColor, color: '#FFFFFF' }">
                {{ feedback.confidenceLabel }}
              </text>
            </view>
            <text class="error-description" v-if="!feedback.correct && feedback.errorDescription">
              {{ feedback.errorDescription }}
            </text>
          </view>
        </view>
        
        <view class="enhanced-stroke-detail" v-if="!feedback.correct">
          <view class="direction-compare">
            <view class="compare-item">
              <text class="compare-label">实际笔向:</text>
              <text class="compare-value actual">{{ feedback.userDirection || feedback.actualDirection || '-' }}</text>
            </view>
            <view class="compare-divider">→</view>
            <view class="compare-item">
              <text class="compare-label">标准笔向:</text>
              <text class="compare-value expected">{{ feedback.expectedDirection || '-' }}</text>
            </view>
          </view>
        </view>
        
        <view class="similarity-bar-section" v-if="feedback.directionSimilarity !== undefined">
          <view class="similarity-labels">
            <text class="similarity-label">笔向相似度</text>
            <text class="similarity-score" :class="feedback.directionSimilarity > 0.6 ? 'high' : 'low'">
              {{ (feedback.directionSimilarity * 100).toFixed(0) }}%
            </text>
          </view>
          <view class="similarity-bar">
            <view 
              class="similarity-fill direction" 
              :style="{ width: (feedback.directionSimilarity * 100) + '%' }"
            ></view>
          </view>
        </view>
        
        <view class="similarity-bar-section" v-if="feedback.positionSimilarity !== undefined">
          <view class="similarity-labels">
            <text class="similarity-label">位置相似度</text>
            <text class="similarity-score" :class="feedback.positionSimilarity > 0.6 ? 'high' : 'low'">
              {{ (feedback.positionSimilarity * 100).toFixed(0) }}%
            </text>
          </view>
          <view class="similarity-bar">
            <view 
              class="similarity-fill position" 
              :style="{ width: (feedback.positionSimilarity * 100) + '%' }"
            ></view>
          </view>
        </view>
        
        <view class="similarity-bar-section" v-if="feedback.shapeSimilarity !== undefined">
          <view class="similarity-labels">
            <text class="similarity-label">形状相似度</text>
            <text class="similarity-score" :class="feedback.shapeSimilarity > 0.6 ? 'high' : 'low'">
              {{ (feedback.shapeSimilarity * 100).toFixed(0) }}%
            </text>
          </view>
          <view class="similarity-bar">
            <view 
              class="similarity-fill shape" 
              :style="{ width: (feedback.shapeSimilarity * 100) + '%' }"
            ></view>
          </view>
        </view>
        
        <view class="combined-similarity" v-if="feedback.combinedSimilarity !== undefined">
          <view class="combined-label">综合相似度</view>
          <view class="combined-score" :class="feedback.combinedSimilarity > 0.6 ? 'high' : 'low'">
            {{ (feedback.combinedSimilarity * 100).toFixed(1) }}%
          </view>
        </view>
        
        <view class="stroke-suggestion" v-if="!feedback.correct && (feedback.detailedSuggestion || feedback.suggestion)">
          <text class="suggestion-icon">💡</text>
          <text class="suggestion-text">{{ feedback.detailedSuggestion || feedback.suggestion }}</text>
        </view>
      </view>
    </view>
    
    <view class="strokes-section" v-if="!enhancedFeedbacks?.length && result?.feedbacks?.length">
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
      <view class="action-btn demo-btn" @click="onViewDemo" v-if="result?.character">
        <text class="btn-icon">▶</text>
        <text class="btn-text">查看示范</text>
      </view>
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

interface EnhancedStrokeFeedback {
  userStrokeIndex: number
  templateStrokeIndex: number
  correct: boolean
  errorType: string
  errorDisplayName: string
  errorDescription: string
  userDirection: string
  expectedDirection: string
  directionSimilarity: number
  positionSimilarity: number
  shapeSimilarity: number
  combinedSimilarity: number
  detailedSuggestion: string
  strokeNumber: string
  confidenceLabel: string
  confidenceColor: string
  highlightData: HighlightData
}

interface HighlightData {
  type: string
  userStrokeIndex: number
  templateStrokeIndex: number
  color: string
  animation: string
  displayText: string
  displayOrder: number
}

interface HighlightSummary {
  allHighlights: HighlightData[]
  correctHighlights: HighlightData[]
  errorHighlights: HighlightData[]
  missingHighlights: HighlightData[]
  extraHighlights: HighlightData[]
  hasOrderErrors: boolean
  hasDirectionErrors: boolean
  hasPositionErrors: boolean
  hasMissingStrokes: boolean
  hasExtraStrokes: boolean
}

interface RecognitionResult {
  character: string
  success: boolean
  overallConfidence: number
  needsReview: boolean
  feedbacks: StrokeFeedback[]
  enhancedFeedbacks: EnhancedStrokeFeedback[]
  standardOrder: string[]
  userOrder: string[]
  demonstration: any[]
  message: string
  overallErrorDescription: string
  highlightSummary: HighlightSummary
}

export default defineComponent({
  name: 'ResultPage',
  setup() {
    const result = ref<RecognitionResult | null>(null)
    
    const character = ref('')
    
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
    
    const enhancedFeedbacks = computed(() => {
      return result.value?.enhancedFeedbacks || []
    })
    
    const highlightSummary = computed(() => {
      return result.value?.highlightSummary
    })
    
    const hasAnyErrors = computed(() => {
      if (!highlightSummary.value) return false
      return highlightSummary.value.hasOrderErrors ||
             highlightSummary.value.hasDirectionErrors ||
             highlightSummary.value.hasPositionErrors ||
             highlightSummary.value.hasMissingStrokes ||
             highlightSummary.value.hasExtraStrokes
    })
    
    const overallErrorDescription = computed(() => {
      if (!result.value) return ''
      return result.value.overallErrorDescription || ''
    })
    
    const getHighlightTypeLabel = (type: string): string => {
      const labels: Record<string, string> = {
        'correct': '✓ 正确',
        'order': '🔄 笔顺',
        'direction': '↗ 笔向',
        'position': '📍 位置',
        'shape': '📐 形状',
        'missing': '❓ 缺笔',
        'extra': '➕ 多笔',
        'connected': '🔗 连笔'
      }
      return labels[type] || type
    }
    
    const getAnimationIcon = (animation: string): string => {
      const icons: Record<string, string> = {
        'pulse': '💫',
        'flash': '⚡',
        'bounce': '🔄',
        'none': ''
      }
      return icons[animation] || '✨'
    }
    
    onMounted(() => {
      const pages = getCurrentPages()
      const currentPage = pages[pages.length - 1]
      const options = currentPage.options as any
      
      if (options.data) {
        try {
          result.value = JSON.parse(decodeURIComponent(options.data))
          character.value = result.value.character || ''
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
    
    const onViewDemo = () => {
      if (character.value) {
        uni.showToast({
          title: '请返回练习页查看示范',
          icon: 'none',
          duration: 2000
        })
        setTimeout(() => {
          uni.navigateBack()
        }, 1500)
      }
    }
    
    return {
      result,
      character,
      resultStatus,
      resultIcon,
      resultTitle,
      barColor,
      confidenceLabel,
      enhancedFeedbacks,
      highlightSummary,
      hasAnyErrors,
      overallErrorDescription,
      getHighlightTypeLabel,
      getAnimationIcon,
      onRetry,
      onNext,
      onViewDemo
    }
  }
})
</script>

<style scoped lang="scss">
.result-page {
  min-height: 100vh;
  background-color: #F5F5F5;
  padding-bottom: 240rpx;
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

.error-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 15rpx;
  margin-top: 20rpx;
}

.error-tag {
  display: flex;
  align-items: center;
  padding: 10rpx 20rpx;
  background-color: #FFF3E0;
  border-radius: 20rpx;
  border: 1rpx solid #FFB74D;
}

.error-icon {
  font-size: 24rpx;
  margin-right: 8rpx;
}

.error-text {
  font-size: 24rpx;
  color: #E65100;
  font-weight: 500;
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

.highlight-section {
  margin: 30rpx 20rpx;
}

.highlight-list {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  overflow: hidden;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.highlight-item {
  display: flex;
  align-items: center;
  padding: 20rpx 25rpx;
  border-bottom: 1rpx solid #F0F0F0;
  
  &:last-child {
    border-bottom: none;
  }
  
  &.correct {
    background-color: #F1F8E9;
  }
  
  &.order,
  &.direction,
  &.position,
  &.shape {
    background-color: #FFF8E1;
  }
  
  &.missing,
  &.extra,
  &.connected {
    background-color: #FFEBEE;
  }
}

.highlight-indicator {
  width: 50rpx;
  height: 50rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 15rpx;
}

.highlight-order {
  font-size: 24rpx;
  font-weight: bold;
  color: #FFFFFF;
}

.highlight-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.highlight-type {
  font-size: 22rpx;
  color: #999999;
  margin-bottom: 4rpx;
}

.highlight-text {
  font-size: 26rpx;
  color: #333333;
  font-weight: 500;
}

.highlight-animation-indicator {
  margin-left: 10rpx;
}

.animation-icon {
  font-size: 24rpx;
}

.enhanced-strokes-section {
  margin: 30rpx 20rpx;
}

.enhanced-stroke-item {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 25rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.enhanced-stroke-header {
  display: flex;
  align-items: flex-start;
  margin-bottom: 20rpx;
}

.enhanced-stroke-number {
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: bold;
  margin-right: 15rpx;
  flex-shrink: 0;
  
  &.correct {
    background-color: #E8F8E8;
    color: #4CD964;
  }
  
  &.incorrect {
    background-color: #FFE8E8;
    color: #FF3B30;
  }
}

.enhanced-stroke-info {
  flex: 1;
}

.enhanced-stroke-status {
  display: flex;
  align-items: center;
  margin-bottom: 8rpx;
  flex-wrap: wrap;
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

.confidence-badge {
  margin-left: 15rpx;
  padding: 4rpx 12rpx;
  border-radius: 12rpx;
  font-size: 22rpx;
  font-weight: 500;
}

.error-description {
  font-size: 24rpx;
  color: #666666;
  line-height: 1.5;
}

.enhanced-stroke-detail {
  background-color: #F8F9FA;
  border-radius: 12rpx;
  padding: 20rpx;
  margin-bottom: 15rpx;
}

.direction-compare {
  display: flex;
  align-items: center;
  justify-content: center;
}

.compare-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10rpx 20rpx;
}

.compare-label {
  font-size: 22rpx;
  color: #999999;
  margin-bottom: 8rpx;
}

.compare-value {
  font-size: 28rpx;
  font-weight: 500;
  padding: 8rpx 16rpx;
  border-radius: 8rpx;
  
  &.actual {
    background-color: #FFEBEE;
    color: #FF3B30;
  }
  
  &.expected {
    background-color: #E3F2FD;
    color: #4A90D9;
  }
}

.compare-divider {
  font-size: 32rpx;
  color: #CCCCCC;
  margin: 0 10rpx;
}

.similarity-bar-section {
  margin-bottom: 15rpx;
}

.similarity-labels {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8rpx;
}

.similarity-label {
  font-size: 24rpx;
  color: #666666;
}

.similarity-score {
  font-size: 24rpx;
  font-weight: 500;
  
  &.high {
    color: #4CD964;
  }
  
  &.low {
    color: #FF3B30;
  }
}

.similarity-bar {
  height: 12rpx;
  background-color: #F0F0F0;
  border-radius: 6rpx;
  overflow: hidden;
}

.similarity-fill {
  height: 100%;
  border-radius: 6rpx;
  transition: width 0.5s ease;
  
  &.direction {
    background: linear-gradient(90deg, #4A90D9, #6BB3F0);
  }
  
  &.position {
    background: linear-gradient(90deg, #FF9500, #FFB74D);
  }
  
  &.shape {
    background: linear-gradient(90deg, #9C27B0, #BA68C8);
  }
}

.combined-similarity {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15rpx 20rpx;
  margin-top: 10rpx;
  margin-bottom: 15rpx;
  background-color: #F5F5F5;
  border-radius: 12rpx;
}

.combined-label {
  font-size: 26rpx;
  color: #666666;
  font-weight: 500;
}

.combined-score {
  font-size: 32rpx;
  font-weight: bold;
  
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
  gap: 15rpx;
  box-shadow: 0 -2rpx 10rpx rgba(0, 0, 0, 0.05);
}

.action-btn {
  flex: 1;
  padding: 24rpx;
  border-radius: 12rpx;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.demo-btn {
  background: linear-gradient(135deg, #FF9500 0%, #E67E22 100%);
  
  .btn-icon {
    font-size: 32rpx;
    color: #FFFFFF;
    margin-bottom: 4rpx;
  }
  
  .btn-text {
    font-size: 24rpx;
    color: #FFFFFF;
  }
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

.btn-icon {
  font-size: 28rpx;
}

.btn-text {
  font-size: 26rpx;
  font-weight: 500;
}
</style>
