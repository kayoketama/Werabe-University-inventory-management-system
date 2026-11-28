import assert from 'node:assert/strict';
import {
  addItemAction,
  issueItemAction,
  recordAuditAction,
  recordPaymentAction,
  recordPurchaseAction,
  recordReturnAction,
  transitionPurchaseAction,
  updateLostStatusAction,
  updateRequestStatusAction,
} from '../services/inventoryActions';
import { getDefaultState } from '../services/storageService';
import { validateStateIntegrity } from '../utils/inventoryMath';

const actor = { username: 'admin', fullName: 'Test Admin' };

function runSuite() {
  let state = getDefaultState();
  assert.equal(validateStateIntegrity(state).length, 0, 'Seed state should pass all invariants');

  // 1. Add item & reject duplicate code
  const addRes = addItemAction(state, actor, {
    itemCode: 'WRU-DBG-001',
    itemName: 'Debug Oscilloscope',
    categoryId: 1,
    description: 'Lab verification unit',
    quantity: 4,
    unit: 'Unit',
    unitPrice: 12000,
    minStockLevel: 2,
    maxStockLevel: 10,
    location: 'Lab A',
    departmentId: 1,
    supplierId: 1,
    condition: 'New',
    dateAdded: '2026-11-28',
  });
  assert.equal(addRes.error, undefined);
  state = addRes.nextState;
  const dupRes = addItemAction(state, actor, {
    itemCode: 'WRU-DBG-001',
    itemName: 'Duplicate',
    categoryId: 1,
    description: '',
    quantity: 1,
    unit: 'Unit',
    unitPrice: 100,
    minStockLevel: 1,
    maxStockLevel: 5,
    location: 'Lab A',
    departmentId: 1,
    supplierId: 1,
    condition: 'New',
    dateAdded: '2026-11-28',
  });
  assert.ok(dupRes.error, 'Duplicate item code must be rejected');

  // 2. Pending purchase -> Received adds stock and creates unpaid invoice
  const itemBefore = state.items[0];
  const poRes = recordPurchaseAction(state, actor, {
    poNumber: 'PO-DBG-900',
    supplierId: 1,
    purchaseDate: '2026-11-28',
    invoiceNumber: 'INV-DBG-900',
    itemId: itemBefore.id,
    quantity: 5,
    unitPrice: 1000,
    subtotal: 5000,
    tax: 750,
    discount: 250,
    workflowStatus: 'Pending',
    paymentStatus: 'Pending',
    receivedBy: actor.fullName,
    notes: 'Pending PO test',
  });
  assert.equal(poRes.error, undefined);
  state = poRes.nextState;
  assert.equal(
    state.items.find((i) => i.id === itemBefore.id)?.quantity,
    itemBefore.quantity,
    'Pending PO should not increment stock before receipt'
  );

  const createdPo = state.purchases[0];
  const recvRes = transitionPurchaseAction(state, actor, createdPo.id, 'Received');
  state = recvRes.nextState;
  assert.equal(
    state.items.find((i) => i.id === itemBefore.id)?.quantity,
    itemBefore.quantity + 5,
    'Transitioning PO to Received should increment stock'
  );

  // 3. Partial payment updates invoice & linked purchase
  const inv = state.invoices.find((i) => i.invoiceNumber === 'INV-DBG-900');
  assert.ok(inv);
  const payRes = recordPaymentAction(state, actor, {
    invoiceId: inv.id,
    supplierId: inv.supplierId,
    paymentDate: '2026-11-28',
    amount: 2000,
    paymentMethod: 'Bank Transfer',
    referenceNumber: 'FT-DBG-1',
    recordedBy: actor.fullName,
    notes: 'Partial settlement',
  });
  assert.equal(payRes.error, undefined);
  state = payRes.nextState;
  const updatedInv = state.invoices.find((i) => i.id === inv.id)!;
  assert.equal(updatedInv.remainingAmount, 3500);
  assert.equal(updatedInv.paymentStatus, 'PARTIALLY PAID');

  // 4. Issue -> Return Lost routes to LostAssets without double-deducting store stock
  const stockAfterPo = state.items.find((i) => i.id === itemBefore.id)!.quantity;
  const issRes = issueItemAction(state, actor, {
    itemId: itemBefore.id,
    employeeId: 1,
    departmentId: 1,
    quantity: 1,
    issueDate: '2026-11-28',
    expectedReturnDate: '2026-12-30',
    issuedBy: actor.fullName,
    notes: 'Debug custody test',
  });
  state = issRes.nextState;
  const issuedId = state.issued[0].id;
  const retLostRes = recordReturnAction(state, actor, {
    issueId: issuedId,
    returnedByEmployeeId: 1,
    returnDate: '2026-11-28',
    conditionBefore: 'Good',
    conditionAfter: 'Lost',
    remarks: 'Lost during field trip',
  });
  state = retLostRes.nextState;
  assert.equal(state.issued[0].status, 'Lost');
  assert.equal(
    state.items.find((i) => i.id === itemBefore.id)!.quantity,
    stockAfterPo - 1,
    'Marking issued item lost should not double-deduct store stock'
  );

  // Recovering lost asset restores stock
  const lostId = state.lostAssets[0].id;
  state = updateLostStatusAction(state, actor, lostId, 'Recovered', 'Found in lab cabinet').nextState;
  assert.equal(state.items.find((i) => i.id === itemBefore.id)!.quantity, stockAfterPo);

  // 5. Audit reconciliation updates quantity
  state = recordAuditAction(
    state,
    actor,
    {
      itemId: itemBefore.id,
      itemCode: itemBefore.itemCode,
      expectedQuantity: stockAfterPo,
      scannedQuantity: stockAfterPo - 2,
      auditDate: '2026-11-28',
      auditedBy: actor.fullName,
      notes: 'Shelf recount',
    },
    true
  ).nextState;
  assert.equal(state.items.find((i) => i.id === itemBefore.id)!.quantity, stockAfterPo - 2);

  // 6. Request completion deducts approved quantity
  const pendingReq = state.requests.find((r) => r.approvalStatus === 'Pending');
  if (pendingReq) {
    state = updateRequestStatusAction(state, actor, pendingReq.id, 'Approved', 1).nextState;
    const beforeReqQty = state.items.find((i) => i.id === pendingReq.itemId)!.quantity;
    state = updateRequestStatusAction(state, actor, pendingReq.id, 'Completed').nextState;
    const afterReqQty = state.items.find((i) => i.id === pendingReq.itemId)!.quantity;
    assert.equal(afterReqQty, beforeReqQty - 1);
  }

  assert.equal(validateStateIntegrity(state).length, 0, 'Final state should pass all invariants');
  console.log('All inventory domain action & invariant checks passed!');
}

runSuite();
