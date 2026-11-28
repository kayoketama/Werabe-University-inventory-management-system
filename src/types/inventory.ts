export type UserRole = 'ADMIN' | 'INVENTORY_MANAGER' | 'DEPARTMENT_MANAGER' | 'STAFF';

export type ItemCondition = 'New' | 'Excellent' | 'Good' | 'Fair' | 'Damaged' | 'Lost';
export type ItemStatus = 'Available' | 'Low Stock' | 'Out of Stock' | 'Issued' | 'Damaged';

export interface AppUser {
  id: number;
  username: string;
  fullName: string;
  email: string;
  phone: string;
  departmentId: number | null;
  role: UserRole;
  status: 'Active' | 'Inactive' | 'Locked';
  passwordNote?: string;
}

export interface Category {
  id: number;
  name: string;
  description: string;
}

export interface Department {
  id: number;
  name: string;
  code: string;
  faculty: string;
  head: string;
  contact: string;
  location: string;
}

export interface Employee {
  id: number;
  fullName: string;
  gender: 'Male' | 'Female' | 'Other';
  phone: string;
  email: string;
  position: string;
  departmentId: number;
  employeeType: 'Academic' | 'Administrative' | 'Technical' | 'Support';
  status: 'Active' | 'On Leave' | 'Inactive';
}

export interface Supplier {
  id: number;
  companyName: string;
  contactPerson: string;
  phone: string;
  email: string;
  address: string;
  tin: string;
  bankName?: string;
  bankAccount?: string;
  status: 'Active' | 'Inactive' | 'Blacklisted';
}

export interface InventoryItem {
  id: number;
  itemCode: string;
  barcode?: string;
  itemName: string;
  categoryId: number;
  description: string;
  quantity: number;
  unit: string;
  unitPrice: number;
  minStockLevel: number;
  maxStockLevel: number;
  location: string;
  departmentId: number;
  supplierId: number | null;
  condition: ItemCondition;
  status: ItemStatus;
  dateAdded: string;
  lastUpdated: string;
}

export type PurchaseWorkflowStatus =
  | 'Pending'
  | 'Approved'
  | 'Ordered'
  | 'Received'
  | 'Partially Received'
  | 'Completed'
  | 'Cancelled';

export interface PurchaseRecord {
  id: number;
  poNumber?: string;
  supplierId: number;
  purchaseDate: string;
  invoiceNumber: string;
  itemId: number;
  quantity: number;
  unitPrice: number;
  subtotal?: number;
  tax?: number;
  discount?: number;
  totalAmount: number;
  workflowStatus?: PurchaseWorkflowStatus;
  paymentStatus: 'Paid' | 'Pending' | 'Partial' | 'Unpaid' | 'Overdue' | 'Cancelled';
  receivedBy: string;
  notes: string;
}

export type InvoicePaymentStatus = 'UNPAID' | 'PARTIALLY PAID' | 'PAID' | 'CANCELLED' | 'OVERDUE';

export interface SupplierInvoice {
  id: number;
  invoiceNumber: string;
  supplierId: number;
  purchaseId: number | null;
  invoiceDate: string;
  dueDate: string;
  subtotal: number;
  tax: number;
  discount: number;
  totalAmount: number;
  paidAmount: number;
  remainingAmount: number;
  paymentStatus: InvoicePaymentStatus;
  notes: string;
}

export type PaymentMethod = 'Bank Transfer' | 'Bank Deposit' | 'Cash' | 'Other';

export interface SupplierPayment {
  id: number;
  paymentNumber: string;
  invoiceId: number;
  supplierId: number;
  paymentDate: string;
  amount: number;
  paymentMethod: PaymentMethod;
  referenceNumber: string;
  recordedBy: string;
  notes: string;
}

export interface StockTransaction {
  id: number;
  itemId: number;
  type: 'STOCK_IN' | 'STOCK_OUT' | 'ISSUE' | 'RETURN' | 'DAMAGE' | 'LOST' | 'AUDIT_ADJUST';
  quantity: number;
  referenceNumber: string;
  date: string;
  performedBy: string;
  departmentId?: number;
  supplierId?: number | null;
  purchaseId?: number | null;
  condition?: ItemCondition;
  requestedBy?: string;
  approvedBy?: string;
  purpose?: string;
  notes: string;
}

export interface IssuedAsset {
  id: number;
  assetCode?: string;
  itemId: number;
  employeeId: number;
  departmentId: number;
  quantity: number;
  issueDate: string;
  expectedReturnDate: string;
  issuedBy: string;
  status: 'Active' | 'Returned' | 'Overdue' | 'Lost' | 'Damaged';
  notes: string;
}

export interface ReturnedAsset {
  id: number;
  issueId: number;
  itemId: number;
  returnedByEmployeeId: number;
  returnDate: string;
  conditionBefore: ItemCondition;
  conditionAfter: ItemCondition;
  remarks: string;
}

export type DamageTypeOption =
  | 'Broken'
  | 'Expired'
  | 'Water Damage'
  | 'Electrical Damage'
  | 'Physical Damage'
  | 'Physical'
  | 'Electrical'
  | 'Water'
  | 'Wear & Tear'
  | 'Accidental'
  | 'Obsolete'
  | 'Other';

export type DamageActionOption =
  | 'Repair'
  | 'Replace'
  | 'Dispose'
  | 'Under Investigation'
  | 'Under Repair'
  | 'Write-Off'
  | 'Replaced'
  | 'Pending Review';

export type DamageStatusOption = 'Reported' | 'Under Repair' | 'Resolved' | 'Disposed';

export interface DamagedAsset {
  id: number;
  assetCode?: string;
  itemId: number;
  quantity: number;
  damageType: DamageTypeOption;
  description: string;
  reportedBy: string;
  date: string;
  estimatedLoss: number;
  actionTaken: DamageActionOption;
  status?: DamageStatusOption;
}

export type LostInvestigationStatus =
  | 'Reported'
  | 'Under Investigation'
  | 'Recovered'
  | 'Confirmed Lost'
  | 'Closed';

export interface LostAsset {
  id: number;
  lostCode: string;
  itemId: number;
  assetCode: string;
  quantity: number;
  employeeId: number | null;
  departmentId: number | null;
  reportedDate: string;
  reportedBy: string;
  description: string;
  estimatedValue: number;
  investigationStatus: LostInvestigationStatus;
  resolution: string;
}

export interface InventoryAuditRecord {
  id: number;
  auditCode: string;
  itemId: number;
  itemCode: string;
  expectedQuantity: number;
  scannedQuantity: number;
  missingQuantity: number;
  extraQuantity: number;
  auditDate: string;
  auditedBy: string;
  status: 'Matched' | 'Variance' | 'Reconciled';
  notes: string;
}

export type RequestPriority = 'Low' | 'Normal' | 'High' | 'Urgent';

export type RequestApprovalStatus =
  | 'Pending'
  | 'Manager Approved'
  | 'Approved'
  | 'Partially Approved'
  | 'Rejected'
  | 'Completed'
  | 'Cancelled';

export interface InventoryRequest {
  id: number;
  requesterName: string;
  departmentId: number;
  itemId: number;
  quantity: number;
  approvedQuantity?: number;
  priority?: RequestPriority;
  purpose: string;
  requestDate: string;
  approvalStatus: RequestApprovalStatus;
  managerApprovedBy?: string | null;
  managerApprovalDate?: string | null;
  approvedBy: string | null;
  approvalDate: string | null;
  remarks: string;
}

export interface AuditLogEntry {
  id: number;
  username: string;
  action: string;
  record?: string;
  description: string;
  date: string;
  time: string;
  deviceInfo?: string;
}

export interface AppNotification {
  id: string;
  category:
    | 'LOW_STOCK'
    | 'OUT_OF_STOCK'
    | 'OVERDUE_ASSET'
    | 'PENDING_REQUEST'
    | 'PENDING_APPROVAL'
    | 'UNPAID_INVOICE'
    | 'OVERDUE_INVOICE'
    | 'DAMAGED_ASSET'
    | 'LOST_ASSET';
  title: string;
  message: string;
  severity: 'critical' | 'warning' | 'info';
  targetNav: NavSection;
  targetItemId?: number;
  date: string;
}

export type NavSection =
  | 'dashboard'
  | 'inventory'
  | 'department-inventory'
  | 'inventory-audit'
  | 'categories'
  | 'departments'
  | 'employees'
  | 'suppliers'
  | 'purchases'
  | 'invoices'
  | 'payments'
  | 'stock-in'
  | 'stock-out'
  | 'issued-items'
  | 'returned-items'
  | 'damaged-items'
  | 'lost-assets'
  | 'requests'
  | 'reports'
  | 'users'
  | 'settings'
  | 'java-source';
