# OneMate STATUS v0.1.430 (2026-12-26) — Khata: suppliers, groups, limit, wallet numbers, instalment progress, notifications
Everything in `notes/ONEMATE_STATUS_v0.1.429.md` (and the earlier notes) still stands (Firebase `settings_push` how-to in notes/ONEMATE_STATUS_v0.1.427.md).

## Khata plan (owner chose all 17 services, samples KH9, KH17, home CS-1; "Final" 2026-12-26)
- Step 1 = this build: home CS-1 + 1, 2, 4, 6, 7, 10, 11, 12.
- Step 2 = v0.1.431: 3 cashbook, 5 auto backup, 8 monthly chart, 9 several khatas, 13 one-by-one reminders, 14 memo / invoice.
- Step 3 = v0.1.432: 15 staff khata, 16 voice entry, 17 stock list.

## Changed (v0.1.430)
- Home (light look, sample CS-1): first row = shop-name pill (shop icon, name or "My shop", green cloud when signed in, chevron; tap opens the shop profile) + a customer / supplier switch with counts (person and truck icons). The choice is kept (pref `kindTab` in `onemate_khata_ui`). Group chips under Get / Give when any group exists. New button says "New supplier" on the supplier side.
- 2 Suppliers: `KhataCustomer.kind` (0 customer, 1 supplier; Firestore `kind`, local `kd`). Supplier ledger buttons "Bought on credit" (gave=false, red) and "Paid" (gave=true, green); entry sheet tabs and save text follow; item / qty / rate on the goods side; Remind tile hidden for suppliers. Dark look home still shows everyone in one list.
- 10 Credit limit: `KhataCustomer.limit` (customers only; Firestore `limit`, local `lm`). Saving credit that takes the balance over it asks "Over the credit limit" (Give anyway / Cancel). Limit shown on the ledger card.
- 11 Groups: `KhataCustomer.tag` (Firestore `tag`, local `tg`), field "Area or group" with chips of existing groups in the customer dialog; small blue tag on rows and ledger card; search also finds the group.
- 4 Wallet numbers: shop profile has bKash / Nagad / Rocket (`KhataShop.Info.bkash/nagad/rocket`, `payLines`); reminders add a "To pay / টাকা পাঠাতে" block.
- 6 Instalments: the instalment box now also stores the number of parts on the entry (`KhataEntry.parts`, Firestore `parts`, local `pt`). `KhataInsights.instalments` counts payments in the other direction on or after the plan day; rows show a green bar and "Instalment 2/6" until all parts are paid.
- 7 Receipt photo: was already in the entry sheet (ReceiptField); nothing new.
- 1 + 12 Notifications (new `data/KhataAlerts.kt`, `KhataAlertReceiver`): switches in the shop profile "Return date reminder" (9 am) and "Night summary" (9 pm). Android 13+ asks for POST_NOTIFICATIONS when switched on. Inexact daily alarms (no exact-alarm permission), set again at app start, after a phone restart (RECEIVE_BOOT_COMPLETED) and after an update. The khata screen writes a small snapshot (`khata_alerts` prefs) whenever the khata changes; the alarm reads only that. The night summary stays quiet when nothing happened and nothing is due tomorrow. A tap opens the khata (`openKhata` extra → `KhataAlerts.openAsked` → CalcScreen).
- Manifests (main and measureOn): POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, receiver.
- Backup file and local store carry the new fields.
- Play Data safety: nothing new collected; notifications are local.
- Version 0.1.430 (versionCode 617).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
