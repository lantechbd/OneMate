# OneMate STATUS v0.1.333 (2026-12-19)
Item 51: the tools' number keypad (`ToolKeypadCompact`) opens in the number boxes outside the tool pages, in place of the phone keyboard.
- New `ui/NumberPad.kt`: `rememberNumberPad()`, `Modifier.numberPadFocus()`, `NumberPadHost()`. The box is read-only (so no phone keyboard), the keypad is a Popup at the bottom edge of the window (so it also works in dialogs). Digits, dot, delete, CE, AC use `ToolEdit`; Next moves to the next box or closes the keypad; back closes it.
- Used by: `RefField` (all callers with a number keyboard: Currency, Settings limit box, Measure/Tilt boxes), `KhataInput` (amount, rate), `CncValue`, `ElecField` (number boxes), `BdField` (Electronics sensor values), history filter `AmountBox`, `TimeField` (Account), QR `NumInput`.
- NOT changed: Convert page keypad, Generic tool pages (they already have their own keypad), text boxes, phone-number boxes, PIN boxes, the captcha sum box.
- Known limits: the keypad lies over the page (it does not push the page up), so a box in the lower part of the screen can be hidden by it; the page can be scrolled with the keypad open. The minus (±) key is not in these boxes.
- Not compiled, not tested on a phone. Bracket balance checked. The idea that a read-only box keeps the phone keyboard shut is not tried on a device.
- Version 0.1.333 (versionCode 491).
