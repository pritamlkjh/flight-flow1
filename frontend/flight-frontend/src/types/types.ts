export type Role = 'USER' | 'ADMIN';
export type DealStatus = 'DRAFT' | 'PENDING_REVIEW' | 'SCHEDULED' | 'LIVE' | 'PAUSED' | 'SOLD_OUT' | 'EXPIRED' | 'ARCHIVED';

export interface User {
  id: number;
  fullName: string;
  email: string;
  phone?: string;
  role: Role;
  walletBalance: number;
  loyaltyPoints: number;
  loyaltyTier: 'BRONZE' | 'SILVER' | 'GOLD';
  demoAccount: boolean;
  authProvider?: string;
  avatarUrl?: string;
}

export interface Preferences {
  homeAirportCode: string;
  minBudget: number;
  maxBudget: number;
  preferredVibes: string[];
  preferredCabin: string;
  directOnly: boolean;
  onboardingCompleted: boolean;
}

export interface Airport {
  code: string;
  name: string;
  city: string;
  state?: string;
  country: string;
  latitude: number;
  longitude: number;
  aliases: string;
  international: boolean;
}

export interface Airline {
  code: string;
  name: string;
  accentColor: string;
  cabinBagKg: number;
  checkinBagKg: number;
}

export interface Deal {
  id: number;
  flightNumber: string;
  airlineCode: string;
  airlineName: string;
  airlineColor: string;
  departureCode: string;
  arrivalCode: string;
  departureCity: string;
  arrivalCity: string;
  departureTime: string;
  arrivalTime: string;
  durationMinutes: number;
  stops: number;
  layoverAirport?: string;
  aircraftType: string;
  cabinClass: string;
  cabinBagKg: number;
  checkinBagKg: number;
  originalPrice: number;
  price: number;
  discountPct: number;
  studentDiscountPct: number;
  seniorDiscountPct: number;
  armedForcesDiscountPct: number;
  totalSeats: number;
  availableSeats: number;
  status: DealStatus;
  dynamicPricingEnabled: boolean;
  minDynamicPrice?: number;
  maxDynamicPrice?: number;
  expiryTime: string;
  cancellationPolicyCode: string;
  aiSummary?: string;
  dealQualityLabel: string;
  dealQualityScore: number;
  buyAdvice: string;
  buyAdviceReason: string;
  vibeTags: string[];
  arrivalLat: number;
  arrivalLng: number;
  departureLat: number;
  departureLng: number;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface RecommendedDeal {
  deal: Deal;
  matchScore: number;
  whyRecommended: string[];
}

export interface HomeRecommendations {
  homeAirport: string;
  personalized: boolean;
  pickedForYou: RecommendedDeal[];
  weekendEscapes: RecommendedDeal[];
  under5000: RecommendedDeal[];
  trendingNow: RecommendedDeal[];
}

export interface PriceAnalysis {
  dealId: number;
  routeKey: string;
  currentPrice: number;
  routeMedian: number;
  routeMin: number;
  routeMax: number;
  qualityLabel: string;
  qualityScore: number;
  buyAdvice: string;
  buyAdviceReason: string;
  history: { recordedAt: string; price: number; reason: string }[];
}

export interface ConnectingRoute {
  leg1: Deal;
  leg2: Deal;
  layoverMinutes: number;
  totalDurationMinutes: number;
  totalPrice: number;
  selfTransfer: boolean;
  warning: string;
}

export interface HeatmapCell {
  date: string;
  minPrice: number;
  dealCount: number;
}

export interface ExploreDestination {
  airportCode: string;
  city: string;
  name: string;
  region: string;
  latitude: number;
  longitude: number;
  departureLat: number;
  departureLng: number;
  minPrice: number;
  dealCount: number;
  cheapestDealId: number;
  vibeTags: string[];
  bestMonths: string;
  avgDailyBudget: number;
  description: string;
}

export interface Seat {
  id: number;
  dealId: number;
  seatCode: string;
  rowNum: number;
  colLetter: string;
  seatType: 'WINDOW' | 'AISLE' | 'MIDDLE';
  extraFee: number;
  exitRow: boolean;
  overWing: boolean;
  powerOutlet: boolean;
  status: 'AVAILABLE' | 'HELD' | 'BOOKED';
  heldByUserId?: number;
  heldUntil?: string;
}

export interface Passenger {
  id?: number;
  fullName: string;
  passengerType: 'ADULT' | 'CHILD' | 'INFANT';
  age: number;
  seatCode?: string;
  mealPreference: string;
  specialAssistance?: string;
}

export interface RefundSlab {
  label: string;
  refundPct: number;
  estimatedAmount: number;
}

export interface Booking {
  id: number;
  pnr: string;
  dealId: number;
  contactEmail: string;
  contactPhone: string;
  specialFareType: string;
  status: string;
  baseFare: number;
  taxesAndFees: number;
  addonsTotal: number;
  seatFeesTotal: number;
  discountAmount: number;
  walletUsed: number;
  totalAmount: number;
  payableAmount: number;
  promoCode?: string;
  extraBaggageKg: number;
  priorityBoarding: boolean;
  delayInsurance: boolean;
  delayClaimPaid: boolean;
  flightStatus: string;
  gstCompanyName?: string;
  gstNumber?: string;
  refundAmount: number;
  refundMode?: string;
  bookedAt: string;
  cancelledAt?: string;
  passengers: Passenger[];
  deal?: Deal;
  refundTimeline: RefundSlab[];
}

export interface PromoCode {
  id: number;
  code: string;
  description: string;
  discountType: string;
  discountValue: number;
  maxDiscount?: number;
  minOrderAmount: number;
  bankBinPrefix?: string;
  maxUses: number;
  usedCount: number;
  active: boolean;
  expiresAt: string;
}

export interface ItineraryItem {
  id?: number;
  title: string;
  category: string;
  startTime: string;
  endTime: string;
  locationName?: string;
  latitude?: number;
  longitude?: number;
  estimatedCost: number;
  notes?: string;
  sortOrder: number;
  upvotes?: number;
}

export interface ItineraryDay {
  id?: number;
  dayNumber: number;
  dayDate: string;
  theme: string;
  items: ItineraryItem[];
}

export interface Itinerary {
  id: number;
  userId: number;
  bookingId?: number;
  dealId?: number;
  title: string;
  destinationCode: string;
  destinationCity: string;
  startDate: string;
  endDate: string;
  travelersCount: number;
  targetBudget: number;
  flightCost: number;
  estimatedStayCost: number;
  estimatedFoodCost: number;
  estimatedTransitCost: number;
  pace: string;
  travelGroup: string;
  interests: string;
  packingChecklist: string;
  transitTips: string;
  shareToken: string;
  public: boolean;
  generationSource: string;
  days: ItineraryDay[];
}

export interface Review {
  id: number;
  userId: number;
  dealId: number;
  routeKey: string;
  punctuality: number;
  comfort: number;
  crew: number;
  valueScore: number;
  comment: string;
  createdAt: string;
}

export interface WalletSummary {
  balance: number;
  loyaltyPoints: number;
  loyaltyTier: string;
  transactions: { id: number; amount: number; txType: string; referenceCode?: string; description: string; createdAt: string }[];
}

export interface Analytics {
  totalDeals: number;
  liveDeals: number;
  totalBookings: number;
  confirmedBookings: number;
  cancelledBookings: number;
  totalRevenue: number;
  avgOrderValue: number;
  avgOccupancyPct: number;
  topRoutes: { route: string; revenue: number; bookings: number }[];
}

export interface FeatureFlag {
  flagKey: string;
  enabled: boolean;
  description: string;
  updatedAt: string;
}

export interface AuditLog {
  id: number;
  actorEmail: string;
  action: string;
  entityType: string;
  entityId: string;
  beforeJson?: string;
  afterJson?: string;
  createdAt: string;
}

export interface CopilotResponse {
  answer: string;
  source: string;
  citations: { sourceDoc: string; sectionRef: string; title: string }[];
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  category: string;
  linkUrl?: string;
  read: boolean;
  createdAt: string;
}

export interface PriceAlert {
  id: number;
  departureCode: string;
  arrivalCode: string;
  targetPrice: number;
  active: boolean;
  triggeredAt?: string;
}

export interface SupportTicket {
  id: number;
  userId: number;
  pnr?: string;
  subject: string;
  message: string;
  status: string;
  adminNote?: string;
  createdAt: string;
}