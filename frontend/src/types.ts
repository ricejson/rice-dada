export interface User {
  id: string;
  userAccount: string;
  userName: string;
  userAvatar?: string;
  userProfile?: string;
  userRole: "user" | "admin" | "ban";
}
export interface App {
  id: string;
  appName: string;
  appDesc: string;
  appIcon: string;
  appType: number;
  scoringStrategy: number;
  userId: string;
  reviewStatus: number;
  reviewMessage?: string;
  createTime: string;
}
export interface Option {
  key: string;
  value: string;
  score: number | null;
  prop: string | null;
}
export interface Item {
  title: string;
  options: Option[];
}
export interface Question {
  id: string;
  appId: string;
  userId: string;
  questionContent: Item[];
}
export interface QuestionGenerateRequest {
  appId: string;
  questionCount: number;
  optionCount: number;
}
export interface GeneratedQuestion {
  appId: string;
  userId: string;
  questionContent: Item[];
}
export interface Rule {
  id: string;
  appId: string;
  resultName: string;
  resultDesc: string;
  resultPicture: string;
  resultProp: string;
  resultScoreRange: number | null;
}
export interface Answer {
  id: string;
  appId: string;
  userId: string;
  choices: string;
  resultName: string;
  resultDesc: string;
  resultPicture: string;
  resultScore: number | null;
  createTime: string;
}
export interface Page<T> {
  records: T[];
  total: number;
  current: number;
  size: number;
}
