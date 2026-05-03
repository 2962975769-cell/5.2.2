const BASE_URL = 'http://localhost:8080/api'

interface PointData {
  x: number
  y: number
  timestamp: number
  pressure: number
  isLiftPen: boolean
}

interface StrokeData {
  points: PointData[]
  strokeIndex: number
}

interface RecognitionRequest {
  character: string
  strokes: StrokeData[]
  userId?: string
  deviceId?: string
}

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

interface DemonstrationPoint {
  x: number
  y: number
  strokeIndex: number
  timestamp: number
}

interface DemonstrationData {
  character: string
  totalStrokes: number
  strokes: DemonstrationStroke[]
}

interface DemonstrationStroke {
  strokeIndex: number
  points: DemonstrationPoint[]
  direction: string
  duration: number
}

interface RecognitionResponse {
  character: string
  success: boolean
  overallConfidence: number
  needsReview: boolean
  feedbacks: StrokeFeedback[]
  enhancedFeedbacks: EnhancedStrokeFeedback[]
  standardOrder: string[]
  userOrder: string[]
  demonstration: DemonstrationPoint[]
  demonstrationData: DemonstrationData
  message: string
  overallErrorDescription: string
  highlightSummary: HighlightSummary
}

interface DemonstrationResponse {
  success: boolean
  message?: string
  character?: string
  totalStrokes?: number
  strokes?: DemonstrationStroke[]
}

class RecognitionApi {
  private baseUrl: string

  constructor(baseUrl: string = BASE_URL) {
    this.baseUrl = baseUrl
  }

  setBaseUrl(url: string) {
    this.baseUrl = url
  }

  async recognize(request: RecognitionRequest): Promise<RecognitionResponse> {
    return new Promise((resolve, reject) => {
      uni.request({
        url: `${this.baseUrl}/recognition/recognize`,
        method: 'POST',
        data: request,
        header: {
          'Content-Type': 'application/json'
        },
        success: (res) => {
          if (res.statusCode === 200) {
            resolve(res.data as RecognitionResponse)
          } else {
            reject(new Error(`请求失败: ${res.statusCode}`))
          }
        },
        fail: (err) => {
          console.error('识别请求失败:', err)
          reject(err)
        }
      })
    })
  }

  async getDemonstration(character: string): Promise<DemonstrationResponse> {
    return new Promise((resolve, reject) => {
      uni.request({
        url: `${this.baseUrl}/recognition/demonstration/${encodeURIComponent(character)}`,
        method: 'GET',
        success: (res) => {
          if (res.statusCode === 200) {
            resolve(res.data as DemonstrationResponse)
          } else {
            reject(new Error(`请求失败: ${res.statusCode}`))
          }
        },
        fail: (err) => {
          console.error('获取示范数据失败:', err)
          reject(err)
        }
      })
    })
  }

  async healthCheck(): Promise<boolean> {
    return new Promise((resolve) => {
      uni.request({
        url: `${this.baseUrl}/recognition/health`,
        method: 'GET',
        success: (res) => {
          resolve(res.statusCode === 200)
        },
        fail: () => {
          resolve(false)
        }
      })
    })
  }
}

export const recognitionApi = new RecognitionApi()

export type {
  PointData,
  StrokeData,
  RecognitionRequest,
  StrokeFeedback,
  EnhancedStrokeFeedback,
  HighlightData,
  HighlightSummary,
  DemonstrationPoint,
  DemonstrationStroke,
  DemonstrationData,
  DemonstrationResponse,
  RecognitionResponse
}
