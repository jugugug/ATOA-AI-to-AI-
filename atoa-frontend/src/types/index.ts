export interface User {
  id: number
  username: string
  email: string
  phone: string
  role: 'SEEKER' | 'RECRUITER'
  createdAt: string
}

export interface AuthResponse {
  code: number
  message: string
  data: {
    accessToken: string
    refreshToken: string
    tokenType: string
    expiresIn: number
    user: User
  }
}

export interface Resume {
  id: number
  userId: number
  name: string
  age: number | null
  education: string
  university: string
  yearsOfExperience: number | null
  skills: string
  experience: string
  expectedSalary: string
  expectedPosition: string
  selfSummary: string
  attachmentUrl: string
  aiSummary: string
  isAiEnabled: boolean
  createdAt: string
  updatedAt: string
}

export interface JobPosting {
  id: number
  userId: number
  title: string
  companyName: string
  companySize: string
  location: string
  salaryRange: string
  educationRequired: string
  experienceRequired: string
  skillsRequired: string
  jobDescription: string
  bonusPoints: string
  status: 'OPEN' | 'CLOSED' | 'PAUSED'
  isAiEnabled: boolean
  createdAt: string
  updatedAt: string
}

export interface MatchResult {
  id: number
  resumeId: number
  jobId: number
  resumeName: string
  jobTitle: string
  seekerScore: number | null
  seekerReason: string
  seekerRisk: string
  seekerWillApply: boolean | null
  recruiterScore: number | null
  recruiterReason: string
  recruiterRisk: string
  recruiterShortlisted: boolean | null
  overallScore: number | null
  status: string
  recommendation: string
  report: string
  isDesensitized: boolean
  createdAt: string
  updatedAt: string
}

export interface Notification {
  id: number
  type: string
  title: string
  content: string
  isRead: boolean
  link: string | null
  createdAt: string
}

export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}
