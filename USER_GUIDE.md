# Offline Inventory — User Guide

An offline-first Android inventory management app designed for phones and tablets. All products, stock batches, expiry reminders, stock counts, and reorder forecasts are stored locally on your device—no internet connection or account is required.

---

## 1. Quick Start

1. **Install & Launch** the app on your Android phone or tablet (Android 8.0 / API 26 or newer).
2. **Add your first item** from the **Inventory** tab by tapping **+ Add Item**.
3. **Grant optional permissions** when prompted:
   - **Camera** — enables offline barcode and QR code scanning on the **Inventory** and **Count** tabs.
   - **Notifications** (Android 13+) — enables daily background alerts for expiring or expired stock.
4. Use the **bottom navigation bar** to switch between the four workspaces:
   - **Inventory** — add, edit, delete, search, add batches, and deduct stock.
   - **Expiry** — view expiring/expired batches and customize reminder windows.
   - **Count** — perform physical stock counts and review audit history.
   - **Reorder** — view low-stock and velocity-based order suggestions and receive incoming stock.

---

## 2. Managing Inventory (Inventory Tab)

### Add a Product
1. Tap **+ Add Item** (floating button at the bottom-right, or the button shown when the list is empty).
2. Fill in the product details:
   - **Product name \*** *(required)* — display name of the item.
   - **SKU / Barcode \*** *(required, unique)* — type a code or tap the **scanner icon** to scan a barcode with the camera.
   - **Category** — optional grouping label (defaults to `General`).
   - **Min stock** — low-stock threshold that triggers a reorder warning.
   - **Target stock** — desired stock level used to calculate suggested order quantities (must be `>= Min stock`).
   - **Avg daily use** — average units consumed or sold per day (used for lead-time forecasts; leave `0` to use static min-stock alerts only).
   - **Lead days** — expected supplier delivery time in days.
3. *(Optional)* Fill in **Initial Stock**:
   - **Opening quantity** — starting units for the first batch.
   - **Set expiry date (optional)** — leave unset for non-perishable items.
   - **Remind days before expiry** — how many days ahead of expiry to alert you (default `7`).
4. Tap **Save**.

> **Note:** Duplicate SKUs are blocked to prevent accidentally overwriting an existing product.

### Edit or Delete a Product
- Tap the **pencil icon** on a product card to update its name, SKU, category, thresholds, daily usage, or lead time.
- Tap the **trash icon** on a product card to delete it. Confirming deletion permanently removes the product along with all its batches and audit logs.

### Search & Scan to Filter
- Type a product **name**, **SKU**, or **category** in the search bar to filter the list live.
- Tap the **scanner icon** inside the search bar to scan a product barcode and jump straight to that item.

### Manage Batches (FEFO)
Each product can hold multiple batches with different quantities, expiry dates, and reminder windows.
- **Add a batch:** Tap **+ Batch** on a product card, enter quantity, optionally pick an expiry date, set reminder days, and tap **Save**.
- **View & edit batches:** Tap **Batches (N)** to expand the list, then tap **Edit** next to any batch to change its quantity, expiry date, or reminder window—or tap **Delete** inside the dialog to remove the batch.
- **Deduct stock (FEFO):** Tap **Deduct** on a product card and enter the quantity to remove. Stock is automatically deducted using **FEFO (First Expired, First Out)**—batches expiring soonest are used first, and non-perishable batches are used last.

---

## 3. Camera Barcode & QR Scanner

The scanner runs **100% offline** using CameraX and the bundled ML Kit model.

### Where You Can Scan
| Location | What Scanning Does |
| --- | --- |
| **Inventory → Search bar** | Filters the product list by the scanned barcode/SKU |
| **Inventory → Add/Edit Product → SKU field** | Fills the SKU/Barcode input automatically |
| **Count → Scan button** | Finds the matching product by SKU and increments its count by `+1` |

### Supported Formats
- **1D Barcodes:** EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar
- **2D Codes:** QR Code, Data Matrix, Aztec, PDF417

### Hardware Controls & Tips
- **Flash On / Off** — available on devices with a camera flash unit; helpful in dim stockrooms.
- **Front / Back Camera** — switch lenses when both cameras are present. On tablets without a rear camera, the app automatically falls back to the front camera.
- Hold the barcode steadily inside the white reticle box; a green box highlights the code and a short haptic pulse confirms the scan.
- If camera permission was denied earlier, tap **Allow Camera** on the scanner prompt (or enable Camera permission in Android Settings → Apps).

---

## 4. Custom Expiry Date Reminders (Expiry Tab)

The app checks batches **automatically once per day at 9:00 AM local time** (when battery is not low) and groups alerts by urgency.

### Urgency Levels
- **EXPIRED** — expiry date is in the past (high-priority alert channel).
- **URGENT** — expires today or within the next 3 days (high-priority alert channel).
- **UPCOMING** — more than 3 days away, but inside that batch's custom `Remind days before` window (default-priority channel).

### Actions on the Expiry Tab
- **Edit** — tap **Edit** on any listed batch to update its expiry date (or clear it to mark as non-perishable) and adjust **Remind days before**. Changing either field resets its sent flag so a fresh alert can fire on the new schedule.
- **Check Now** — runs an immediate background check instead of waiting for the next 9:00 AM cycle.
- **Enable Alerts** — appears on Android 13+ if notification permission has not yet been granted. Alerts are not marked as sent while notifications are blocked.

---

## 5. Inventory Count / Stocktake (Count Tab)

Use the **Count** tab to reconcile physical shelf counts against recorded stock.

### Workflow
1. Enter counted quantities in two ways:
   - **Manually:** type the counted number in the **Count** field beside any product.
   - **With the camera:** tap **Scan**, scan each item's barcode, and its draft count increments by `+1` per scan. (Scanning an unknown SKU shows a snackbar notification.)
2. Check the live **Variance** (`Counted − Expected`) shown under each counted item:
   - `0` — matches recorded stock.
   - Negative (`-N`) — shortage.
   - Positive (`+N`) — surplus.
3. *(Optional)* Enter **Audit notes** (e.g., `"Weekly aisle check"` or `"Damaged unit"`).
4. Tap **Reconcile (N)** to apply all entered counts in a single database transaction, or **Clear** to discard your draft.

### How Reconciliation Updates Stock
- Every reconciled product creates an immutable entry under **Recent Audit Logs** with expected quantity, counted quantity, variance, notes, and timestamp.
- **Shortages** (`variance < 0`) are automatically deducted from the earliest-expiring batches (FEFO).
- **Surpluses** (`variance > 0`) are added to the product's latest batch (or a new non-perishable batch if none exists).

---

## 6. Reorder Recommendations (Reorder Tab)

The **Reorder** tab monitors inventory levels in real time and recommends what to order.

### Summary Counters
- **Out** — current stock is `0`.
- **Critical** — stock will run out before the supplier can deliver (`days of supply <= leadTimeDays`).
- **Low** — current stock is at or below `minStockThreshold`.

### How Suggestions Are Calculated
A product appears when **either** rule triggers:
1. **Static Threshold Rule:** `currentStock <= minStockThreshold`
2. **Velocity Forecast Rule:** when `avgDailyUsage > 0` and `(currentStock / avgDailyUsage) <= leadTimeDays`

Suggested order quantity:
```text
suggestedOrderQty = max(targetStockLevel - currentStock, ceil(avgDailyUsage * leadTimeDays))
```

Items are sorted with **out-of-stock** products first, then lowest days of supply remaining.

### Receiving an Order
Tap **Receive** on any recommendation card to open a batch dialog pre-filled with the suggested order quantity. Adjust quantity, add an optional expiry date and reminder window, and tap **Save** to add the incoming stock as a new batch.

---

## 7. Data Storage & Troubleshooting

- **100% Local Storage:** All data is saved on-device in SQLite (`offline_inventory.db`). Uninstalling the app or clearing app storage permanently erases inventory data.
- **Barcode not matching on Count tab:** Verify the scanned value matches the product's **SKU / Barcode** field exactly (case-insensitive). You can edit a product's SKU by tapping the pencil icon on the **Inventory** tab and rescanning it.
- **Not receiving expiry notifications:**
  1. Ensure **Notifications** permission is granted for the app (tap **Enable Alerts** on the **Expiry** tab or check Android Settings).
  2. Confirm the batch has `quantity > 0`, an expiry date set, and is within its **Remind days before** window.
  3. Tap **Check Now** on the **Expiry** tab to test immediately.
- **Camera preview unavailable:** Confirm **Camera** permission is allowed and no other app is locking the camera. On devices without any camera, you can still enter SKUs and counts manually.
