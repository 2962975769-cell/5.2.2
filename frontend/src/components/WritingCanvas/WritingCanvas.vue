<template>
  <view class="writing-canvas-container">
    <view class="canvas-wrapper" :style="{ width: canvasWidth + 'px', height: canvasHeight + 'px' }">
      <canvas
        class="writing-canvas"
        :style="{ width: canvasWidth + 'px', height: canvasHeight + 'px' }"
        canvas-id="writingCanvas"
        @touchstart="onTouchStart"
        @touchmove="onTouchMove"
        @touchend="onTouchEnd"
        disable-scroll="true"
      ></canvas>
      
      <canvas
        class="grid-canvas"
        :style="{ width: canvasWidth + 'px', height: canvasHeight + 'px' }"
        canvas-id="gridCanvas"
      ></canvas>
      
      <view class="demo-overlay" v-if="isDemoMode">
        <view class="demo-status-bar">
          <text class="demo-status-text">
            {{ demoStatusText }}
          </text>
          <view class="demo-controls" v-if="demoStrokes.length > 0">
            <view class="demo-control-btn" @click="stopDemo">
              <text class="control-icon">⏹</text>
            </view>
          </view>
        </view>
      </view>
    </view>
    
    <view class="stroke-info">
      <text class="stroke-count" :class="{ 'demo-active': isDemoMode }">
        {{ isDemoMode ? demoStatusText : '第 ' + (currentStroke + 1) + ' 笔' }}
      </text>
      <text class="total-strokes" v-if="targetStrokes > 0">/ {{ targetStrokes }} 笔</text>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, onMounted, watch, computed } from 'vue'

export interface PointData {
  x: number
  y: number
  timestamp: number
  pressure: number
  isLiftPen: boolean
}

export interface StrokeData {
  points: PointData[]
  strokeIndex: number
}

export interface DemonstrationStroke {
  strokeIndex: number
  points: DemonstrationPoint[]
  direction: string
  duration: number
}

export interface DemonstrationPoint {
  x: number
  y: number
  timestamp: number
}

export default defineComponent({
  name: 'WritingCanvas',
  props: {
    targetCharacter: {
      type: String,
      default: ''
    },
    targetStrokes: {
      type: Number,
      default: 0
    },
    canvasWidth: {
      type: Number,
      default: 300
    },
    canvasHeight: {
      type: Number,
      default: 300
    },
    strokeColor: {
      type: String,
      default: '#333333'
    },
    strokeWidth: {
      type: Number,
      default: 4
    },
    demoStrokeColor: {
      type: String,
      default: '#4A90D9'
    },
    demoStrokeWidth: {
      type: Number,
      default: 6
    }
  },
  emits: ['strokeComplete', 'strokesUpdate', 'writingComplete', 'demoStart', 'demoProgress', 'demoComplete'],
  setup(props, { emit }) {
    const currentStroke = ref(0)
    const strokes = ref<StrokeData[]>([])
    const currentStrokePoints = ref<PointData[]>([])
    const isDrawing = ref(false)
    
    const isDemoMode = ref(false)
    const demoStrokes = ref<DemonstrationStroke[]>([])
    const demoCurrentStroke = ref(0)
    const demoCurrentPoint = ref(0)
    const demoAnimationId: any = ref(null)
    const demoStatusText = ref('')
    
    let ctx: UniApp.CanvasContext | null = null
    let gridCtx: UniApp.CanvasContext | null = null
    
    const hasStrokes = computed(() => strokes.value.length > 0 || currentStrokePoints.value.length > 0)
    
    onMounted(() => {
      initCanvas()
      drawGrid()
    })
    
    watch(() => props.targetCharacter, () => {
      stopDemo()
      clearAll()
    })
    
    const initCanvas = () => {
      ctx = uni.createCanvasContext('writingCanvas')
      gridCtx = uni.createCanvasContext('gridCanvas')
      
      if (ctx) {
        ctx.setStrokeStyle(props.strokeColor)
        ctx.setLineWidth(props.strokeWidth)
        ctx.setLineCap('round')
        ctx.setLineJoin('round')
      }
    }
    
    const drawGrid = () => {
      if (!gridCtx) return
      
      gridCtx.clearRect(0, 0, props.canvasWidth, props.canvasHeight)
      gridCtx.setStrokeStyle('#E0E0E0')
      gridCtx.setLineWidth(1)
      
      const centerX = props.canvasWidth / 2
      const centerY = props.canvasHeight / 2
      
      gridCtx.beginPath()
      gridCtx.moveTo(centerX, 0)
      gridCtx.lineTo(centerX, props.canvasHeight)
      gridCtx.stroke()
      
      gridCtx.beginPath()
      gridCtx.moveTo(0, centerY)
      gridCtx.lineTo(props.canvasWidth, centerY)
      gridCtx.stroke()
      
      gridCtx.setStrokeStyle('#F0F0F0')
      gridCtx.beginPath()
      gridCtx.moveTo(0, 0)
      gridCtx.lineTo(props.canvasWidth, props.canvasHeight)
      gridCtx.stroke()
      
      gridCtx.beginPath()
      gridCtx.moveTo(props.canvasWidth, 0)
      gridCtx.lineTo(0, props.canvasHeight)
      gridCtx.stroke()
      
      gridCtx.draw()
    }
    
    const getCanvasPoint = (e: any): PointData => {
      const touch = e.touches ? e.touches[0] : e.changedTouches[0]
      
      const x = touch.x
      const y = touch.y
      
      return {
        x: x,
        y: y,
        timestamp: Date.now(),
        pressure: touch.force || 0.5,
        isLiftPen: false
      }
    }
    
    const onTouchStart = (e: any) => {
      if (isDemoMode.value) return
      
      isDrawing.value = true
      
      const point = getCanvasPoint(e)
      currentStrokePoints.value = [point]
      
      if (ctx) {
        ctx.beginPath()
        ctx.moveTo(point.x, point.y)
      }
    }
    
    const onTouchMove = (e: any) => {
      if (isDemoMode.value || !isDrawing.value) return
      
      const point = getCanvasPoint(e)
      currentStrokePoints.value.push(point)
      
      if (ctx) {
        ctx.lineTo(point.x, point.y)
        ctx.stroke()
        ctx.draw(true)
      }
    }
    
    const onTouchEnd = (e: any) => {
      if (isDemoMode.value || !isDrawing.value || currentStrokePoints.value.length === 0) return
      
      isDrawing.value = false
      
      const lastPoint = currentStrokePoints.value[currentStrokePoints.value.length - 1]
      lastPoint.isLiftPen = true
      
      const strokeData: StrokeData = {
        points: [...currentStrokePoints.value],
        strokeIndex: currentStroke.value
      }
      
      strokes.value.push(strokeData)
      currentStroke.value++
      
      emit('strokeComplete', strokeData)
      emit('strokesUpdate', [...strokes.value])
      
      if (props.targetStrokes > 0 && currentStroke.value >= props.targetStrokes) {
        emit('writingComplete', [...strokes.value])
      }
      
      currentStrokePoints.value = []
    }
    
    const undo = () => {
      if (isDemoMode.value || strokes.value.length === 0) return
      
      strokes.value.pop()
      currentStroke.value = Math.max(0, currentStroke.value - 1)
      
      emit('strokesUpdate', [...strokes.value])
      
      redrawCanvas()
    }
    
    const clearAll = () => {
      strokes.value = []
      currentStroke.value = 0
      currentStrokePoints.value = []
      
      emit('strokesUpdate', [])
      
      redrawCanvas()
    }
    
    const redrawCanvas = () => {
      if (!ctx) return
      
      ctx.clearRect(0, 0, props.canvasWidth, props.canvasHeight)
      
      for (const stroke of strokes.value) {
        if (stroke.points.length < 2) continue
        
        ctx.beginPath()
        ctx.moveTo(stroke.points[0].x, stroke.points[0].y)
        
        for (let i = 1; i < stroke.points.length; i++) {
          ctx.lineTo(stroke.points[i].x, stroke.points[i].y)
        }
        
        ctx.stroke()
      }
      
      ctx.draw()
    }
    
    const startDemo = (strokes: DemonstrationStroke[]) => {
      if (!strokes || strokes.length === 0) {
        uni.showToast({ title: '没有示范数据', icon: 'none' })
        return
      }
      
      stopDemo()
      
      demoStrokes.value = strokes
      isDemoMode.value = true
      demoCurrentStroke.value = 0
      demoCurrentPoint.value = 0
      
      emit('demoStart')
      
      playNextStroke()
    }
    
    const playNextStroke = () => {
      if (demoCurrentStroke.value >= demoStrokes.value.length) {
        completeDemo()
        return
      }
      
      const stroke = demoStrokes.value[demoCurrentStroke.value]
      demoStatusText.value = `示范：第 ${stroke.strokeIndex + 1} 笔（${stroke.direction}）`
      
      emit('demoProgress', {
        strokeIndex: demoCurrentStroke.value,
        totalStrokes: demoStrokes.value.length,
        direction: stroke.direction
      })
      
      demoCurrentPoint.value = 0
      animateStroke(stroke)
    }
    
    const animateStroke = (stroke: DemonstrationStroke) => {
      if (!ctx || demoCurrentPoint.value >= stroke.points.length) {
        demoCurrentStroke.value++
        setTimeout(() => {
          playNextStroke()
        }, 300)
        return
      }
      
      if (demoCurrentPoint.value === 0) {
        const firstPoint = stroke.points[0]
        ctx.setStrokeStyle(props.demoStrokeColor)
        ctx.setLineWidth(props.demoStrokeWidth)
        ctx.setLineCap('round')
        ctx.setLineJoin('round')
        ctx.beginPath()
        ctx.moveTo(firstPoint.x, firstPoint.y)
        demoCurrentPoint.value++
      }
      
      const animateStep = () => {
        if (demoCurrentPoint.value >= stroke.points.length) {
          ctx.stroke()
          ctx.draw(true)
          demoCurrentStroke.value++
          setTimeout(() => {
            playNextStroke()
          }, 300)
          return
        }
        
        const point = stroke.points[demoCurrentPoint.value]
        ctx.lineTo(point.x, point.y)
        ctx.stroke()
        ctx.draw(true)
        ctx.beginPath()
        ctx.moveTo(point.x, point.y)
        
        demoCurrentPoint.value++
        
        demoAnimationId.value = setTimeout(animateStep, 20)
      }
      
      animateStep()
    }
    
    const stopDemo = () => {
      if (demoAnimationId.value) {
        clearTimeout(demoAnimationId.value)
        demoAnimationId.value = null
      }
      
      isDemoMode.value = false
      demoStrokes.value = []
      demoCurrentStroke.value = 0
      demoCurrentPoint.value = 0
      demoStatusText.value = ''
      
      if (ctx) {
        ctx.setStrokeStyle(props.strokeColor)
        ctx.setLineWidth(props.strokeWidth)
      }
      
      redrawCanvas()
    }
    
    const completeDemo = () => {
      demoStatusText.value = '示范完成'
      emit('demoComplete')
      
      setTimeout(() => {
        stopDemo()
      }, 1000)
    }
    
    const getStrokes = (): StrokeData[] => {
      return [...strokes.value]
    }
    
    const getCurrentStroke = (): number => {
      return currentStroke.value
    }
    
    return {
      currentStroke,
      strokes,
      hasStrokes,
      isDemoMode,
      demoStatusText,
      onTouchStart,
      onTouchMove,
      onTouchEnd,
      undo,
      clearAll,
      getStrokes,
      getCurrentStroke,
      startDemo,
      stopDemo
    }
  }
})
</script>

<style scoped lang="scss">
.writing-canvas-container {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.canvas-wrapper {
  position: relative;
  background-color: #FFFFFF;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.1);
}

.writing-canvas {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 2;
}

.grid-canvas {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 1;
}

.demo-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  z-index: 10;
  pointer-events: none;
}

.demo-status-bar {
  position: absolute;
  top: 10rpx;
  left: 10rpx;
  right: 10rpx;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10rpx 20rpx;
  background-color: rgba(74, 144, 217, 0.9);
  border-radius: 8rpx;
  pointer-events: auto;
}

.demo-status-text {
  font-size: 24rpx;
  color: #FFFFFF;
  font-weight: 500;
}

.demo-controls {
  display: flex;
  gap: 10rpx;
}

.demo-control-btn {
  width: 40rpx;
  height: 40rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: rgba(255, 255, 255, 0.2);
  border-radius: 50%;
}

.control-icon {
  font-size: 20rpx;
  color: #FFFFFF;
}

.stroke-info {
  margin-top: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  color: #666666;
}

.stroke-count {
  font-size: 32rpx;
  font-weight: 500;
  color: #4A90D9;
  
  &.demo-active {
    color: #FF9500;
    animation: pulse 1s infinite;
  }
}

.total-strokes {
  margin-left: 8rpx;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.7;
  }
}
</style>
