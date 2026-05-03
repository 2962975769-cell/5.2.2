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

interface RecognitionResponse {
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
  RecognitionResponse
}
