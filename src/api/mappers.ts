import type {
  Category,
  DamagedAsset,
  DamageActionOption,
  DamageTypeOption,
  Department,
  Employee,
  InventoryItem,
  InventoryRequest,
  IssuedAsset,
  ItemCondition,
  ItemStatus,
  PurchaseRecord,
  RequestApprovalStatus,
  ReturnedAsset,
  StockTransaction,
  Supplier,
  UserRole,
} from '../types/inventory';
import type { AppUser } from '../types/inventory';
import type {
  CategoryResponse,
  DamagedItemResponse,
  DepartmentResponse,
  EmployeeResponse,
  InventoryRequestResponse,
  IssueResponse,
  ItemResponse,
  PurchaseResponse,
  ReturnResponse,
  StockTransactionResponse,
  SupplierResponse,
  UserResponse,
} from '../types/api';

/**
 * Translation layer from Spring Boot response DTOs to the existing React view
 * models. Fields that the API intentionally omits (contact details, barcode,
 * workflow-only values) are left empty or neutral; no realistic-looking data
 * is invented.
 */

function text(value: string | null | undefined): string {
  return typeof value === 'string' ? value : '';
}

function number(value: number | string | null | undefined): number {
  if (typeof value === 'number') return value;
  if (typeof value === 'string') {
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : 0;
  }
  return 0;
}

function asCondition(value: string | null | undefined): ItemCondition {
  const allowed: ItemCondition[] = ['New', 'Excellent', 'Good', 'Fair', 'Damaged', 'Lost'];
  return allowed.includes(value as ItemCondition) ? (value as ItemCondition) : 'Good';
}

function asItemStatus(value: string | null | undefined): ItemStatus {
  const allowed: ItemStatus[] = ['Available', 'Low Stock', 'Out of Stock', 'Issued', 'Damaged'];
  return allowed.includes(value as ItemStatus) ? (value as ItemStatus) : 'Available';
}

function asUserRole(role: string | undefined): UserRole {
  const allowed: UserRole[] = ['ADMIN', 'INVENTORY_MANAGER', 'DEPARTMENT_MANAGER', 'STAFF'];
  return allowed.includes(role as UserRole) ? (role as UserRole) : 'STAFF';
}

function dateOnly(value: string | null | undefined): string {
  return text(value).slice(0, 10);
}

export function mapItem(dto: ItemResponse): InventoryItem {
  return {
    id: dto.itemId,
    itemCode: text(dto.itemCode),
    itemName: text(dto.itemName),
    categoryId: dto.categoryId,
    description: text(dto.description),
    quantity: dto.quantity,
    unit: text(dto.unit),
    unitPrice: number(dto.unitPrice),
    minStockLevel: dto.minStockLevel,
    maxStockLevel: dto.maxStockLevel,
    location: text(dto.location),
    departmentId: dto.departmentId,
    supplierId: dto.supplierId ?? null,
    condition: asCondition(dto.condition),
    status: asItemStatus(dto.status),
    dateAdded: dateOnly(dto.dateAdded),
    lastUpdated: text(dto.lastUpdated),
  };
}

export function mapCategory(dto: CategoryResponse): Category {
  return { id: dto.categoryId, name: text(dto.categoryName), description: text(dto.description) };
}

export function mapDepartment(dto: DepartmentResponse): Department {
  return {
    id: dto.departmentId,
    name: text(dto.departmentName),
    code: text(dto.departmentCode),
    faculty: text(dto.facultyCollege),
    head: text(dto.headOfDepartment),
    contact: '',
    location: text(dto.location),
  };
}

export function mapEmployee(dto: EmployeeResponse): Employee {
  return {
    id: dto.employeeId,
    fullName: text(dto.fullName),
    gender: 'Other',
    phone: '',
    email: '',
    position: text(dto.position),
    departmentId: dto.departmentId,
    employeeType: 'Support',
    status: 'Active',
  };
}

export function mapSupplier(dto: SupplierResponse): Supplier {
  return {
    id: dto.supplierId,
    companyName: text(dto.companyName),
    contactPerson: text(dto.contactPerson),
    phone: '',
    email: '',
    address: '',
    tin: '',
    status: 'Active',
  };
}

export function mapStockTransaction(dto: StockTransactionResponse): StockTransaction {
  const allowed: StockTransaction['type'][] = [
    'STOCK_IN', 'STOCK_OUT', 'ISSUE', 'RETURN', 'DAMAGE', 'LOST', 'AUDIT_ADJUST',
  ];
  const type = allowed.includes(dto.transactionType as StockTransaction['type'])
    ? (dto.transactionType as StockTransaction['type'])
    : 'AUDIT_ADJUST';
  return {
    id: dto.transactionId,
    itemId: dto.itemId,
    type,
    quantity: dto.quantity,
    referenceNumber: text(dto.referenceNumber),
    date: dateOnly(dto.transactionDate),
    performedBy: text(dto.performedByName),
    purpose: text(dto.purpose),
    notes: text(dto.notes),
  };
}

export function mapIssue(dto: IssueResponse): IssuedAsset {
  const allowed: IssuedAsset['status'][] = ['Active', 'Returned', 'Overdue', 'Lost', 'Damaged'];
  const status = allowed.includes(dto.status as IssuedAsset['status'])
    ? (dto.status as IssuedAsset['status'])
    : 'Active';
  return {
    id: dto.issueId,
    itemId: dto.itemId,
    employeeId: dto.employeeId,
    departmentId: dto.departmentId,
    quantity: dto.quantity,
    issueDate: dateOnly(dto.issueDate),
    expectedReturnDate: dateOnly(dto.expectedReturnDate),
    issuedBy: text(dto.issuedByName),
    status,
    notes: text(dto.notes),
  };
}

export function mapReturn(dto: ReturnResponse): ReturnedAsset {
  return {
    id: dto.returnId,
    issueId: dto.issueId,
    itemId: dto.itemId,
    returnedByEmployeeId: dto.returnedBy,
    returnDate: dateOnly(dto.returnDate),
    conditionBefore: asCondition(dto.conditionBeforeReturn),
    conditionAfter: asCondition(dto.conditionAfterReturn),
    remarks: text(dto.remarks),
  };
}

export function mapDamaged(dto: DamagedItemResponse): DamagedAsset {
  const damageTypes: DamageTypeOption[] = [
    'Broken', 'Expired', 'Water Damage', 'Electrical Damage', 'Physical Damage',
    'Physical', 'Electrical', 'Water', 'Wear & Tear', 'Accidental', 'Obsolete', 'Other',
  ];
  const actions: DamageActionOption[] = [
    'Repair', 'Replace', 'Dispose', 'Under Investigation', 'Under Repair',
    'Write-Off', 'Replaced', 'Pending Review',
  ];
  return {
    id: dto.damageId,
    itemId: dto.itemId,
    quantity: dto.quantity,
    damageType: damageTypes.includes(dto.damageType as DamageTypeOption)
      ? (dto.damageType as DamageTypeOption) : 'Other',
    description: text(dto.description),
    reportedBy: text(dto.reportedBy),
    date: dateOnly(dto.date),
    estimatedLoss: number(dto.estimatedLoss),
    actionTaken: actions.includes(dto.actionTaken as DamageActionOption)
      ? (dto.actionTaken as DamageActionOption) : 'Under Investigation',
  };
}

export function mapRequest(dto: InventoryRequestResponse): InventoryRequest {
  const allowed: RequestApprovalStatus[] = [
    'Pending', 'Manager Approved', 'Approved', 'Partially Approved', 'Rejected', 'Completed', 'Cancelled',
  ];
  const status = allowed.includes(dto.approvalStatus as RequestApprovalStatus)
    ? (dto.approvalStatus as RequestApprovalStatus) : 'Pending';
  return {
    id: dto.requestId,
    requesterName: text(dto.requesterName),
    departmentId: dto.departmentId,
    itemId: dto.itemId,
    quantity: dto.quantity,
    purpose: text(dto.purpose),
    requestDate: dateOnly(dto.requestDate),
    approvalStatus: status,
    approvedBy: dto.approvedByName ?? null,
    approvalDate: dateOnly(dto.approvalDate) || null,
    remarks: text(dto.remarks),
  };
}

export function mapPurchase(dto: PurchaseResponse): PurchaseRecord | null {
  const line = dto.items?.[0];
  if (!line) {
    return null;
  }
  const payments: PurchaseRecord['paymentStatus'][] = [
    'Paid', 'Pending', 'Partial', 'Unpaid', 'Overdue', 'Cancelled',
  ];
  const paymentStatus = payments.includes(dto.paymentStatus as PurchaseRecord['paymentStatus'])
    ? (dto.paymentStatus as PurchaseRecord['paymentStatus']) : 'Pending';
  return {
    id: dto.purchaseId,
    supplierId: dto.supplierId,
    purchaseDate: dateOnly(dto.purchaseDate),
    invoiceNumber: text(dto.invoiceNumber),
    itemId: line.itemId,
    quantity: line.quantity,
    unitPrice: number(line.unitPrice),
    totalAmount: number(dto.totalAmount),
    paymentStatus,
    receivedBy: text(dto.receivedByName),
    notes: text(dto.notes),
  };
}

export function mapUser(dto: UserResponse): AppUser {
  const allowed: AppUser['status'][] = ['Active', 'Inactive', 'Locked'];
  return {
    id: dto.userId,
    username: text(dto.username),
    fullName: text(dto.fullName),
    email: text(dto.email),
    phone: text(dto.phone),
    departmentId: dto.departmentId ?? null,
    role: asUserRole(dto.roles?.[0]),
    status: allowed.includes(dto.status as AppUser['status'])
      ? (dto.status as AppUser['status']) : 'Active',
  };
}
