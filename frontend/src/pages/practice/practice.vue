<template>
  <view class="practice-page">
    <view class="character-header">
      <view class="character-display">
        <text class="character-large" v-if="currentCharacter">{{ currentCharacter }}</text>
        <text class="character-placeholder" v-else>请选择汉字</text>
      </view>
      <view class="character-info" v-if="currentCharacter">
        <text class="stroke-info-text">{{ strokeCount }} 笔</text>
        <text class="stroke-order" v-if="strokeOrderText">笔顺: {{ strokeOrderText }}</text>
      </view>
    </view>
    
    <view class="canvas-section">
      <view class="canvas-title">请在下方书写汉字</view>
      <WritingCanvas
        ref="writingCanvasRef"
        :target-character="currentCharacter"
        :target-strokes="strokeCount"
        :canvas-width="canvasWidth"
        :canvas-height="canvasHeight"
        @strokesUpdate="onStrokesUpdate"
        @writingComplete="onWritingComplete"
      />
    </view>
    
    <view class="action-buttons">
      <view class="action-btn undo-btn" @click="onUndo" :class="{ disabled: !hasStrokes }">
        <text class="btn-icon">↩</text>
        <text class="btn-text">撤销</text>
      </view>
      
      <view class="action-btn clear-btn" @click="onClear" :class="{ disabled: !hasStrokes }">
        <text class="btn-icon">✕</text>
        <text class="btn-text">清空</text>
      </view>
      
      <view class="action-btn submit-btn" @click="onSubmit" :class="{ disabled: strokes.length === 0 }">
        <text class="btn-icon">✓</text>
        <text class="btn-text">提交</text>
      </view>
      
      <view class="action-btn demo-btn" @click="onShowDemo">
        <text class="btn-icon">▶</text>
        <text class="btn-text">示范</text>
      </view>
    </view>
    
    <view class="loading-mask" v-if="isSubmitting">
      <view class="loading-content">
        <text class="loading-text">正在分析中...</text>
        <view class="loading-spinner"></view>
      </view>
    </view>
    
    <view class="character-selector" v-if="showSelector">
      <view class="selector-header">
        <text class="selector-title">选择练习汉字</text>
        <text class="selector-close" @click="showSelector = false">✕</text>
      </view>
      <view class="selector-content">
        <view 
          class="character-item" 
          v-for="char in commonCharacters" 
          :key="char"
          @click="selectCharacter(char)"
        >
          <text class="character-item-text">{{ char }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, computed, onMounted, getCurrentInstance } from 'vue'
import WritingCanvas, { type StrokeData, type DemonstrationStroke } from '@/components/WritingCanvas/WritingCanvas.vue'
import { recognitionApi, type DemonstrationResponse } from '@/api/recognition'

interface RecognitionResult {
  character: string
  success: boolean
  overallConfidence: number
  needsReview: boolean
  feedbacks: any[]
  standardOrder: string[]
  userOrder: string[]
  demonstration: any[]
  message: string
}

interface ScaleInfo {
  scaleX: number
  scaleY: number
  offsetX: number
  offsetY: number
}

export default defineComponent({
  name: 'PracticePage',
  components: {
    WritingCanvas
  },
  setup() {
    const instance = getCurrentInstance()
    const writingCanvasRef = ref<InstanceType<typeof WritingCanvas> | null>(null)
    
    const currentCharacter = ref('一')
    const strokeCount = ref(1)
    const strokeOrderText = ref('横')
    const strokes = ref<StrokeData[]>([])
    const hasStrokes = computed(() => strokes.value.length > 0)
    
    const canvasWidth = ref(300)
    const canvasHeight = ref(300)
    
    const isSubmitting = ref(false)
    const showSelector = ref(false)
    
    const commonCharacters = ref(['一', '二', '三', '十', '人', '大', '天', '上', '下', '中', '口', '日', '月', '水', '火'])
    
    const characterTemplates: Record<string, { count: number; order: string }> = {
      '一': { count: 1, order: '横' },
      '二': { count: 2, order: '横、横' },
      '三': { count: 3, order: '横、横、横' },
      '十': { count: 2, order: '横、竖' },
      '人': { count: 2, order: '撇、捺' }
    }
    
    onMounted(() => {
      initCanvasSize()
      loadCharacterInfo()
    })
    
    const initCanvasSize = () => {
      const systemInfo = uni.getSystemInfoSync()
      const screenWidth = systemInfo.windowWidth
      const padding = 40
      canvasWidth.value = screenWidth - padding * 2
      canvasHeight.value = canvasWidth.value
    }
    
    const loadCharacterInfo = () => {
      const template = characterTemplates[currentCharacter.value]
      if (template) {
        strokeCount.value = template.count
        strokeOrderText.value = template.order
      }
    }
    
    const onStrokesUpdate = (newStrokes: StrokeData[]) => {
      strokes.value = newStrokes
    }
    
    const onWritingComplete = (newStrokes: StrokeData[]) => {
      strokes.value = newStrokes
      console.log('书写完成，笔画数:', newStrokes.length)
    }
    
    const onUndo = () => {
      if (!hasStrokes.value) return
      writingCanvasRef.value?.undo()
    }
    
    const onClear = () => {
      if (!hasStrokes.value) return
      writingCanvasRef.value?.clearAll()
    }
    
    const onSubmit = async () => {
      if (strokes.value.length === 0) {
        uni.showToast({
          title: '请先书写汉字',
          icon: 'none'
        })
        return
      }
      
      isSubmitting.value = true
      
      try {
        const userId = uni.getStorageSync('userId') || 'user_' + Date.now()
        
        const request = {
          character: currentCharacter.value,
          strokes: strokes.value.map((s, idx) => ({
            points: s.points.map(p => ({
              x: p.x,
              y: p.y,
              timestamp: p.timestamp,
              pressure: p.pressure,
              isLiftPen: p.isLiftPen
            })),
            strokeIndex: idx
          })),
          userId: userId,
          deviceId: 'web'
        }
        
        const result = await recognitionApi.recognize(request)
        
        if (result.success) {
          uni.navigateTo({
            url: `/pages/result/result?data=${encodeURIComponent(JSON.stringify(result))}`
          })
        } else {
          uni.showToast({
            title: result.message || '识别失败',
            icon: 'none'
          })
        }
      } catch (error) {
        console.error('提交识别失败:', error)
        uni.showToast({
          title: '网络错误，请重试',
          icon: 'none'
        })
      } finally {
        isSubmitting.value = false
      }
    }
    
    const onShowDemo = async () => {
      if (!currentCharacter.value) {
        uni.showToast({
          title: '请先选择汉字',
          icon: 'none'
        })
        return
      }
      
      uni.showLoading({ title: '加载示范中...' })
      
      try {
        const result = await recognitionApi.getDemonstration(currentCharacter.value)
        
        uni.hideLoading()
        
        if (result.success && result.strokes && result.strokes.length > 0) {
          const demoStrokes = adaptDemoStrokesToCanvas(result.strokes)
          
          writingCanvasRef.value?.clearAll()
          
          setTimeout(() => {
            writingCanvasRef.value?.startDemo(demoStrokes)
          }, 100)
        } else {
          fallbackDemoWithTemplate()
        }
      } catch (error) {
        console.error('获取示范数据失败:', error)
        uni.hideLoading()
        fallbackDemoWithTemplate()
      }
    }
    
    const adaptDemoStrokesToCanvas = (serverStrokes: any[]): DemonstrationStroke[] => {
      if (!serverStrokes || serverStrokes.length === 0) {
        return []
      }
      
      const scaleInfo = calculateScaleInfo(serverStrokes)
      
      return serverStrokes.map((stroke: any, idx: number) => {
        return {
          strokeIndex: idx,
          direction: stroke.direction || `第${idx + 1}笔`,
          duration: stroke.duration || 1000,
          points: (stroke.points || []).map((point: any, pointIdx: number) => ({
            x: scalePointX(point.x, scaleInfo),
            y: scalePointY(point.y, scaleInfo),
            timestamp: point.timestamp || pointIdx * 20
          }))
        }
      })
    }
    
    const calculateScaleInfo = (strokes: any[]): ScaleInfo => {
      let minX = Infinity, maxX = -Infinity
      let minY = Infinity, maxY = -Infinity
      
      strokes.forEach((stroke: any) => {
        (stroke.points || []).forEach((point: any) => {
          const x = typeof point.x === 'number' ? point.x : point.x ?? 0
          const y = typeof point.y === 'number' ? point.y : point.y ?? 0
          minX = Math.min(minX, x)
          maxX = Math.max(maxX, x)
          minY = Math.min(minY, y)
          maxY = Math.max(maxY, y)
        })
      })
      
      if (minX === Infinity) {
        return { scaleX: 1, scaleY: 1, offsetX: 0, offsetY: 0 }
      }
      
      const padding = 30
      const dataWidth = Math.max(maxX - minX, 1)
      const dataHeight = Math.max(maxY - minY, 1)
      const targetWidth = canvasWidth.value - padding * 2
      const targetHeight = canvasHeight.value - padding * 2
      
      const scaleX = targetWidth / dataWidth
      const scaleY = targetHeight / dataHeight
      const scale = Math.min(scaleX, scaleY)
      
      const scaledWidth = dataWidth * scale
      const scaledHeight = dataHeight * scale
      
      const offsetX = padding + (targetWidth - scaledWidth) / 2 - minX * scale
      const offsetY = padding + (targetHeight - scaledHeight) / 2 - minY * scale
      
      return { scaleX: scale, scaleY: scale, offsetX, offsetY }
    }
    
    const scalePointX = (x: number, scaleInfo: ScaleInfo): number => {
      if (x >= 0 && x <= 1) {
        return x * canvasWidth.value
      }
      return x * scaleInfo.scaleX + scaleInfo.offsetX
    }
    
    const scalePointY = (y: number, scaleInfo: ScaleInfo): number => {
      if (y >= 0 && y <= 1) {
        return y * canvasHeight.value
      }
      return y * scaleInfo.scaleY + scaleInfo.offsetY
    }
    
    const fallbackDemoWithTemplate = () => {
      const template = characterTemplates[currentCharacter.value]
      if (!template) {
        uni.showToast({ title: '暂无该字示范', icon: 'none' })
        return
      }
      
      const directions = template.order.split('、')
      const demoStrokes: DemonstrationStroke[] = []
      
      const centerX = canvasWidth.value / 2
      const centerY = canvasHeight.value / 2
      const strokeLength = Math.min(canvasWidth.value, canvasHeight.value) * 0.35
      const strokeGap = strokeLength * 0.3
      
      const startY = centerY - ((template.count - 1) * strokeGap) / 2
      
      for (let i = 0; i < template.count; i++) {
        const points = generateSimpleStrokePoints(i, directions[i], centerX, startY + i * strokeGap, strokeLength)
        
        demoStrokes.push({
          strokeIndex: i,
          direction: directions[i],
          duration: 1000,
          points: points
        })
      }
      
      writingCanvasRef.value?.clearAll()
      
      setTimeout(() => {
        writingCanvasRef.value?.startDemo(demoStrokes)
      }, 100)
    }
    
    const generateSimpleStrokePoints = (
      strokeIdx: number,
      direction: string,
      centerX: number,
      baseY: number,
      length: number
    ) => {
      const points: { x: number; y: number; timestamp: number }[] = []
      const stepCount = 20
      
      let startX = centerX - length / 2
      let startY = baseY
      let endX = centerX + length / 2
      let endY = baseY
      
      switch (direction) {
        case '横':
          startX = centerX - length / 2
          startY = baseY
          endX = centerX + length / 2
          endY = baseY
          break
        case '竖':
          startX = centerX
          startY = baseY - length / 4
          endX = centerX
          endY = baseY + length / 2
          break
        case '撇':
          startX = centerX
          startY = baseY - length / 4
          endX = centerX - length / 2
          endY = baseY + length / 3
          break
        case '捺':
          startX = centerX
          startY = baseY - length / 4
          endX = centerX + length / 2
          endY = baseY + length / 3
          break
        default:
          startX = centerX - length / 2
          startY = baseY
          endX = centerX + length / 2
          endY = baseY
      }
      
      for (let i = 0; i <= stepCount; i++) {
        const t = i / stepCount
        points.push({
          x: startX + (endX - startX) * t,
          y: startY + (endY - startY) * t,
          timestamp: i * 50
        })
      }
      
      return points
    }
    
    const selectCharacter = (char: string) => {
      currentCharacter.value = char
      loadCharacterInfo()
      showSelector.value = false
      writingCanvasRef.value?.clearAll()
    }
    
    return {
      writingCanvasRef,
      currentCharacter,
      strokeCount,
      strokeOrderText,
      strokes,
      hasStrokes,
      canvasWidth,
      canvasHeight,
      isSubmitting,
      showSelector,
      commonCharacters,
      onStrokesUpdate,
      onWritingComplete,
      onUndo,
      onClear,
      onSubmit,
      onShowDemo,
      selectCharacter
    }
  }
})
</script>

<style scoped lang="scss">
.practice-page {
  min-height: 100vh;
  background-color: #F5F5F5;
  padding: 20rpx;
  box-sizing: border-box;
}

.character-header {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
  display: flex;
  align-items: center;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.character-display {
  width: 120rpx;
  height: 120rpx;
  background: linear-gradient(135deg, #4A90D9 0%, #357ABD 100%);
  border-radius: 16rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 30rpx;
}

.character-large {
  font-size: 64rpx;
  font-weight: bold;
  color: #FFFFFF;
}

.character-placeholder {
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.7);
}

.character-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.stroke-info-text {
  font-size: 32rpx;
  font-weight: 500;
  color: #333333;
  margin-bottom: 10rpx;
}

.stroke-order {
  font-size: 26rpx;
  color: #666666;
}

.canvas-section {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.canvas-title {
  font-size: 28rpx;
  color: #666666;
  text-align: center;
  margin-bottom: 20rpx;
}

.action-buttons {
  display: flex;
  justify-content: space-between;
  padding: 0 20rpx;
}

.action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 120rpx;
  height: 120rpx;
  background-color: #FFFFFF;
  border-radius: 16rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.1);
}

.btn-icon {
  font-size: 40rpx;
  margin-bottom: 8rpx;
}

.undo-btn .btn-icon {
  color: #FF9500;
}

.clear-btn .btn-icon {
  color: #FF3B30;
}

.submit-btn .btn-icon {
  color: #4CD964;
}

.demo-btn .btn-icon {
  color: #4A90D9;
}

.btn-text {
  font-size: 24rpx;
  color: #666666;
}

.action-btn.disabled {
  opacity: 0.5;
}

.loading-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.loading-content {
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 40rpx 60rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.loading-text {
  font-size: 30rpx;
  color: #333333;
  margin-bottom: 20rpx;
}

.loading-spinner {
  width: 60rpx;
  height: 60rpx;
  border: 4rpx solid #E0E0E0;
  border-top-color: #4A90D9;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.character-selector {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background-color: #FFFFFF;
  border-radius: 32rpx 32rpx 0 0;
  max-height: 60vh;
  z-index: 999;
}

.selector-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 30rpx;
  border-bottom: 1rpx solid #F0F0F0;
}

.selector-title {
  font-size: 32rpx;
  font-weight: 500;
  color: #333333;
}

.selector-close {
  font-size: 36rpx;
  color: #999999;
}

.selector-content {
  padding: 30rpx;
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
}

.character-item {
  width: 100rpx;
  height: 100rpx;
  background-color: #F5F5F5;
  border-radius: 16rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.character-item:active {
  background-color: #E0E0E0;
}

.character-item-text {
  font-size: 40rpx;
  font-weight: 500;
  color: #333333;
}
</style>
