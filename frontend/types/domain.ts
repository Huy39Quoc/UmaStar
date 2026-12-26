export type Role =
  | "LOGISTICS_MANAGER"
  | "TRANSPORT_SPECIALIST"
  | "FLEET_COORDINATOR"
  | "DRIVER"
  | "ESCORT"
  | "CUSTOMER";

export type UserStatus = "ACTIVE" | "INACTIVE" | "LOCKED";

export type CustomerType = "CLUB" | "INDIVIDUAL";

export type VehicleType = "HORSE_TRUCK" | "AIR_STALL" | "CRATE";

export type VehicleStatus = "AVAILABLE" | "IN_USE" | "MAINTENANCE";

export type DocType =
  | "VACCINATION_CERT"
  | "HORSE_PASSPORT"
  | "EXPORT_PERMIT"
  | "IMPORT_PERMIT"
  | "HEALTH_CERT"
  | "OTHER";

export type RequirementType = "HEALTH" | "QUARANTINE" | "CUSTOMS";

export type OrderStatus =
  | "PENDING"
  | "APPROVED"
  | "REJECTED"
  | "DOC_PROCESSING"
  | "READY"
  | "IN_TRANSIT"
  | "DELIVERED"
  | "COMPLETED"
  | "CANCELLED";

export type TripStatus =
  | "PLANNED"
  | "DEPARTED"
  | "IN_TRANSIT"
  | "DELIVERED"
  | "CANCELLED";

export type ApprovalStatus =
  | "MISSING"
  | "SUBMITTED"
  | "UNDER_REVIEW"
  | "APPROVED"
  | "REJECTED";

export interface UserSummary {
  id: string;
  fullName: string;
  email: string;
  role: Role;
}

export interface UserProfile {
  id: string;
  fullName: string;
  email: string;
  phone: string | null;
  role: Role;
  status: UserStatus;
  emailVerified: boolean;
  lastLoginAt: string | null;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserSummary;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  password: string;
  phone?: string | null;
  organizationName: string;
  customerType: CustomerType;
}

export interface RegisterResponse {
  userId: string;
  customerId: string;
  fullName: string;
  email: string;
  role: Role;
  organizationName: string;
  customerType: CustomerType;
}

export interface ForgotPasswordRequest {
  email: string;
}

export interface ResetPasswordRequest {
  token: string;
  newPassword: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface UpdateProfileRequest {
  fullName: string;
  phone?: string | null;
}

export interface CreateUserRequest {
  fullName: string;
  email: string;
  password: string;
  phone?: string | null;
  role: Exclude<Role, "CUSTOMER">;
}

export interface Country {
  id: string;
  isoCode: string;
  name: string;
  nameVi: string;
}

export interface CountryDetail extends Country {
  homeCountry: boolean;
  partner: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface City {
  id: string;
  name: string;
  nameVi: string;
  region: string | null;
  timezone: string;
  hasAirport: boolean;
}

export interface CityDetail extends City {
  countryId: string;
  countryName: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Vehicle {
  id: string;
  vehicleType: VehicleType;
  codeOrPlate: string;
  capacityHorses: number;
  carrierName: string | null;
  status: VehicleStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Regulation {
  id: string;
  countryId: string;
  countryName: string;
  countryIsoCode: string;
  cityId: string | null;
  cityName: string | null;
  checkpointName: string | null;
  requirementType: RequirementType;
  description: string | null;
  requiredDocTypes: DocType[];
  quarantineDays: number | null;
  effectiveDate: string | null;
  active: boolean;
  updatedById: string | null;
  updatedByName: string | null;
  createdAt: string;
  updatedAt: string;
}

export type TransportType = "DOMESTIC" | "INTERNATIONAL";

export interface OrderPlace {
  countryId: string;
  countryName: string;
  cityId: string;
  cityName: string;
  address: string | null;
}

export interface OrderSummary {
  id: string;
  orderCode: string;
  customerId: string;
  customerName: string;
  transportType: TransportType;
  status: OrderStatus;
  origin: OrderPlace;
  destination: OrderPlace;
  requestedDeparture: string;
  requestedArrival: string | null;
  horseCount: number;
  quotedPrice: number | null;
  currency: string | null;
  createdAt: string;
}

export interface OrderHorse {
  horseId: string;
  horseName: string;
  microchipNo: string;
  stallNumber: string | null;
  specialNote: string | null;
  preTransportNote: string | null;
  preTransportPhotoUrls: string[];
}

export interface OrderDetail extends OrderSummary {
  specialRequirements: string | null;
  rejectReason: string | null;
  cancelReason: string | null;
  approvedAt: string | null;
  specialist: UserSummary | null;
  coordinator: UserSummary | null;
  assignedAt: string | null;
  horses: OrderHorse[];
  updatedAt: string;
}

export interface OrderSearchParams {
  status?: OrderStatus;
  transportType?: TransportType;
  departureFrom?: string;
  sort?: string;
  keyword?: string;
  page?: number;
  size?: number;
}

export interface ApproveOrderRequest {
  quotedPrice: number;
  currency: string;
  specialistId: string;
  coordinatorId: string;
}

export interface AssignOrderRequest {
  specialistId?: string;
  coordinatorId?: string;
}

export interface SummaryReport {
  generatedAt: string;
  ordersByStatus: Partial<Record<OrderStatus, number>>;
  activeTrips: number;
  openIncidents: number;
  highSeverityOpenIncidents: number;
  pendingRouteChanges: number;
  last30Days: {
    from: string;
    to: string;
    completedOrders: number;
    revenue: { currency: string; orderCount: number; totalRevenue: number }[];
    onTimeRatePercent: number | null;
  };
}
