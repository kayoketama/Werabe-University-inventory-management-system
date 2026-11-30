/**
 * Types mirroring the Spring Boot API DTOs from werabe-api.
 *
 * These are transport types only. Dates arrive as ISO strings and BigDecimal
 * fields are serialized as JSON numbers (some clients may receive strings).
 */
export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  userId: number;
  username: string;
  roles: string[];
  permissions: string[];
}

export interface ApiErrorBody {
  status: number;
  error: string;
  message: string;
}

export interface OperationResponse {
  status: string;
  message: string;
}

export interface DashboardResponse {
  totalItems: number;
  availableItems: number;
  issuedItems: number;
  lowStockItems: number;
  damagedItems: number;
  totalDepartments: number;
  totalSuppliers: number;
  totalInventoryValue: number | string;
  inventoryByDepartment: Record<string, number>;
  itemsByCategory: Record<string, number>;
  stockInMonthly: Record<string, number>;
  stockOutMonthly: Record<string, number>;
}

export interface ItemResponse {
  itemId: number;
  itemCode: string;
  itemName: string;
  categoryId: number;
  categoryName: string | null;
  description: string | null;
  quantity: number;
  unit: string | null;
  unitPrice: number | string | null;
  totalValue: number | string | null;
  minStockLevel: number;
  maxStockLevel: number;
  location: string | null;
  departmentId: number;
  departmentName: string | null;
  supplierId: number | null;
  supplierName: string | null;
  condition: string | null;
  status: string | null;
  dateAdded: string | null;
  lastUpdated: string | null;
}

export interface CategoryResponse {
  categoryId: number;
  categoryName: string;
  description: string | null;
  itemCount: number;
}

export interface DepartmentResponse {
  departmentId: number;
  departmentName: string;
  departmentCode: string | null;
  facultyCollege: string | null;
  headOfDepartment: string | null;
  location: string | null;
}

export interface EmployeeResponse {
  employeeId: number;
  fullName: string;
  position: string | null;
  departmentId: number;
  departmentName: string | null;
  employeeType: string | null;
  status: string | null;
}

export interface SupplierResponse {
  supplierId: number;
  companyName: string;
  contactPerson: string | null;
  status: string | null;
}

export interface StockTransactionResponse {
  transactionId: number;
  itemId: number;
  itemName: string | null;
  itemCode: string | null;
  transactionType: string;
  quantity: number;
  referenceNumber: string | null;
  transactionDate: string | null;
  performedBy: number;
  performedByName: string | null;
  departmentName: string | null;
  supplierName: string | null;
  purpose: string | null;
  notes: string | null;
}

export interface IssueResponse {
  issueId: number;
  itemId: number;
  itemName: string | null;
  employeeId: number;
  employeeName: string | null;
  departmentId: number;
  departmentName: string | null;
  quantity: number;
  issueDate: string | null;
  expectedReturnDate: string | null;
  issuedBy: number;
  issuedByName: string | null;
  status: string | null;
  notes: string | null;
}

export interface ReturnResponse {
  returnId: number;
  issueId: number;
  itemId: number;
  itemName: string | null;
  returnedBy: number;
  returnedByName: string | null;
  returnDate: string | null;
  conditionBeforeReturn: string | null;
  conditionAfterReturn: string | null;
  remarks: string | null;
}

export interface DamagedItemResponse {
  damageId: number;
  itemId: number;
  itemName: string | null;
  quantity: number;
  damageType: string | null;
  description: string | null;
  reportedBy: string | null;
  date: string | null;
  estimatedLoss: number | string | null;
  actionTaken: string | null;
}

export interface InventoryRequestResponse {
  requestId: number;
  requesterId: number;
  requesterName: string | null;
  departmentId: number;
  departmentName: string | null;
  itemId: number;
  itemName: string | null;
  quantity: number;
  purpose: string | null;
  requestDate: string | null;
  approvalStatus: string | null;
  approvedBy: number | null;
  approvedByName: string | null;
  approvalDate: string | null;
  remarks: string | null;
}

export interface PurchaseItemResponse {
  itemId: number;
  itemName: string | null;
  quantity: number;
  unitPrice: number | string | null;
}

export interface PurchaseResponse {
  purchaseId: number;
  supplierId: number;
  supplierName: string | null;
  purchaseDate: string | null;
  invoiceNumber: string | null;
  totalAmount: number | string;
  paymentStatus: string | null;
  receivedByName: string | null;
  notes: string | null;
  items: PurchaseItemResponse[];
}

export interface UserResponse {
  userId: number;
  username: string;
  fullName: string | null;
  email: string | null;
  phone: string | null;
  departmentId: number | null;
  departmentName: string | null;
  status: string | null;
  roles: string[];
}

export interface RoleResponse {
  roleId: number;
  roleName: string;
  description: string | null;
}

export interface PermissionResponse {
  permissionId: number;
  permissionCode: string;
  description: string | null;
}

export interface ReportResponse {
  reportType: string;
  headers: string[];
  rows: string[][];
  rowCount: number;
}

export interface StockInRequest {
  itemId: number;
  quantity: number;
  supplierId: number | null;
  referenceNumber: string | null;
  date: string;
  receivedBy: string | null;
  notes: string | null;
}

export interface StockOutRequest {
  itemId: number;
  quantity: number;
  departmentId: number;
  requestedBy: string | null;
  approvedBy: string | null;
  date: string;
  purpose: string | null;
  referenceNumber: string | null;
  notes: string | null;
}

export interface IssueRequest {
  itemId: number;
  employeeId: number;
  departmentId: number;
  quantity: number;
  issueDate: string;
  expectedReturnDate: string;
  notes: string | null;
}

export interface ReturnRequest {
  issueId: number;
  returnedBy: number;
  returnDate: string;
  conditionBeforeReturn: string;
  conditionAfterReturn: string;
  remarks: string | null;
}

export interface DamagedItemRequest {
  itemId: number;
  quantity: number;
  damageType: string;
  description: string | null;
  reportedBy: string | null;
  date: string;
  estimatedLoss: number | string | null;
  actionTaken: string | null;
}

export interface InventoryRequestCreateRequest {
  departmentId: number;
  itemId: number;
  quantity: number;
  purpose: string | null;
  requestDate: string;
  remarks: string | null;
}

export interface RequestActionRequest {
  remarks: string | null;
}

export interface PurchaseCreateRequest {
  supplierId: number;
  purchaseDate: string;
  invoiceNumber: string;
  itemId: number;
  quantity: number;
  unitPrice: number | string;
  paymentStatus: string;
  notes: string | null;
}

export interface UserCreateRequest {
  username: string;
  password: string;
  fullName: string | null;
  email: string | null;
  phone: string | null;
  departmentId: number | null;
  status: string;
  roleName: string;
}

export interface UserUpdateRequest {
  fullName: string | null;
  email: string | null;
  phone: string | null;
  departmentId: number | null;
  status: string;
  roleName: string;
}

export interface PasswordChangeRequest {
  newPassword: string;
}
