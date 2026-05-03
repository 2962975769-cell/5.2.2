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
    </view>
    
    <view class="stroke-info">
      <text class="stroke-count">第 {{ currentStroke + 1 }} 笔</text>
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
    }
  },
  emits: ['strokeComplete', 'strokesUpdate', 'writingComplete'],
  setup(props, { emit }) {
    const currentStroke = ref(0)
    const strokes = ref<StrokeData[]>([])
    const currentStrokePoints = ref<PointData[]>([])
    const isDrawing = ref(false)
    
    let ctx: UniApp.CanvasContext | null = null
    let gridCtx: UniApp.CanvasContext | null = null
    
    const hasStrokes = computed(() => strokes.value.length > 0 || currentStrokePoints.value.length > 0)
    
    onMounted(() => {
      initCanvas()
      drawGrid()
    })
    
    watch(() => props.targetCharacter, () => {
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
      
      const query = uni.createSelectorQuery()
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
      isDrawing.value = true
      
      const point = getCanvasPoint(e)
      currentStrokePoints.value = [point]
      
      if (ctx) {
        ctx.beginPath()
        ctx.moveTo(point.x, point.y)
      }
    }
    
    const onTouchMove = (e: any) => {
      if (!isDrawing.value) return
      
      const point = getCanvasPoint(e)
      currentStrokePoints.value.push(point)
      
      if (ctx) {
        ctx.lineTo(point.x, point.y)
        ctx.stroke()
        ctx.draw(true)
      }
    }
    
    const onTouchEnd = (e: any) => {
      if (!isDrawing.value || currentStrokePoints.value.length === 0) return
      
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
      if (strokes.value.length === 0) return
      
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
      onTouchStart,
      onTouchMove,
      onTouchEnd,
      undo,
      clearAll,
      getStrokes,
      getCurrentStroke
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
}

.total-strokes {
  margin-left: 8rpx;
}
</style>
