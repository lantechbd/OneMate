# OneMate: pages still to bring to the standard page (serial = catalog number, fixed)

Rule (decision doc ONEMATE_DECISION_STANDARD_PAGE_MODEL.md): every page gets frame + sample numbers + export; a picture/graph only where an exact one exists. We finish them in this order.

## Electrical Basic (E-list, screenshot 14 Dec)
E1 Ohm and power - DONE (model page)
E2 AC and three-phase | E3 Current from kW, kVA, HP | E4 Cable size | E5 Voltage drop | E6 MCB and fuse | E7 House load | E8 Bill and cost | E9 IPS/UPS backup | E10 Solar system | E11 Motor current | E12 Transformer (Partial) | E13 PF capacitor

## Electrical Advanced (61)
E14 Generator size | E15 Series-parallel, RC, XL/XC (Partial) | E16 AWG and mm2 | E17 Star-delta, mesh, node | E18 Thevenin and Norton | E19 RLC, resonance, phasor | E20 Transients | E21 Harmonics (THD) | E22 Unbalanced three-phase | E23 Motor speed, torque, efficiency | E24 Starter, contactor, overload | E25 Single-phase motor capacitor | E26 VFD | E27 Transformer tests | E28 Rewinding | E29 Short circuit | E30 Cable heat rating | E31 Earthing | E32 RCCB and earth loop | E33 Relay and CT/PT | E34 Lightning and surge | E35 Arc flash (Partial) | E36 Conduit and tray | E37 Busbar and cable loss | E38 Demand factor and DB | E39 Lighting design | E40 Fan and AC size | E41 Pump motor | E42 Overhead line sag | E43 Energy saving | E44 Solar pump and strings | E45 Battery bank and EV | E46 Wiring diagrams (Soon, no calculator) | E47 Symbols, IP, wire colours (Partial, list) | E48 Test checklist (list) | E49 Quiz (Soon) | E51 Per unit and fault | E52 Load flow (Partial) | E53 Protection coordination | E54 Substation | E55 Grounding grid | E56 Cable pulling tension | E57 PLC and sensor scaling | E58 Heater and lift load | E59 Net metering | E60 Energy audit | E61 ATS and generator fuel | E62 Power quality

## Other engineering (serials to be added from the catalog lists)
Mechanical Advanced (70), Civil Advanced (97), rest of Engineering Basic: waiting for the user's screenshots.

Status log: 0.1.279 app-wide two-finger zoom with double-tap reset. 0.1.278.2 go-to-top button moved right and hidden at the page end. 0.1.278.1 compile fix (GenPanel waiting). 0.1.278 Mechanical 70, Civil 97 and rest of Engineering on the standard page (152 chains, 53 plain). 0.1.277 Electronics EL19-EL93 standard pages (65 chains, 6 plain). 0.1.276 drawings E23, E27b. 0.1.275 drawings on E17, E18, E19, E22. 0.1.274 E17-E62 answer chains (45 pages, except Arc flash, lists, motor capacitor). 0.1.268 plain frame E2-E14,E16. 0.1.269 E2. 0.1.270 E3. 0.1.271 E4. 0.1.272 E5-E9. 0.1.273 E10-E16 chain pictures; E15 and E17-E62 plain frame + sample + export (Arc flash left out). Next: drawings one by one.

## Electronics (catalog EL-list, checked 14 Dec against the 8 screenshots of 109)
DONE (standard page): EL1-EL18, EL97-EL109 (18 Basic pages and the 13 part-guide pages EL97-EL109 = 31).
PENDING, in this order (serial = catalog number, fixed). Each one gets frame + sample + export + answer chain:
EL19 BJT and relay driver | EL20 MOSFET | EL21 Comparator and op-amps | EL22 Passive filter | EL23 Active filter | EL24 Oscillator and crystal | EL25 Wheatstone and shunt | EL26 TL431 | EL27 Rectifier and ripple | EL28 Buck and boost | EL29 SMPS transformer | EL30 Heatsink | EL31 Resistor watt and fuse | EL32 Transformerless supply | EL33 Trace width | EL34 Via | EL35 Trace resistance and drop | EL36 Impedance | EL37 Differential pair | EL38 Clearance | EL39 Coil | EL40 SMD package and BGA (Partial) | EL41 mil/mm and copper weight | EL42 dB, dBm, RMS | EL43 Frequency and band | EL44 Attenuator | EL45 Antenna | EL46 Matching, VSWR (Partial) | EL47 Link budget | EL48 Logic and K-map | EL50 ADC and DAC | EL51 UART, timer, PWM | EL52 I2C, SPI, CAN | EL53 Seven segment | EL55 Thermistor, PT100 | EL56 4-20 mA | EL57 LDR, photodiode | EL58 Servo, stepper, DC motor | EL59 Amplifier and crossover | EL62 Symbols and resistivity (Partial) | EL63 Fuse wire colours, battery types (Partial) | EL65 Bode plot (Partial) | EL66 High-order filter | EL67 Stability and PLL | EL68 Op-amp offset and GBW | EL69 Noise figure | EL70 Tolerance, Monte Carlo | EL71 SEPIC, Cuk, LLC | EL72 Ferrite and skin depth | EL73 Gate driver and snubber | EL74 Decoupling | EL75 Li-ion and BMS | EL76 Surge and reverse protection | EL77 LED driver | EL78 Derating and MTBF | EL79 Signal integrity | EL80 EMI and EMC | EL81 Stackup and thermal copper | EL82 PCB panel and BOM cost | EL83 Stencil and reflow | EL84 Data rate, Shannon | EL85 Fibre budget | EL86 LoRa airtime | EL87 FIR, IIR, FFT | EL88 PID | EL89 Battery life (Partial) | EL90 Sensor calibration | EL93 Project book and BOM (Partial)
= 68 pages.
NO PAGE YET ("Soon", no calculator, not counted): EL49, EL54, EL60, EL61, EL64, EL91, EL92, EL94, EL95, EL96.

UPDATE 0.1.277: all 68 Electronics pages above now use the standard page (65 with answer chains; Watt and fuse, K-map, Seven segment, Thermistor/PT100, Battery types on the plain frame).

UPDATE 0.1.278: Mechanical Advanced, Civil Advanced and the remaining Engineering pages (205 kinds) are on the standard page; only a few unit-based kinds and one multi-line kind left alone.

- 2026-12-14 v0.1.279.1: page-turn animation also for Basic <-> Convert (swipe and word tap).
- 2026-12-14 v0.1.279.2: zoom limit 1000%.
- 2026-12-14 v0.1.279.3: app zoom wins over board zoom while zoomed.
- 2026-12-14 v0.1.279.4: one-finger move while zoomed; page turn only over the number-key zone.
- 2026-12-14 v0.1.279.5: page turn always over the Basic number block.
- 2026-12-14 v0.1.279.6: page turn over the whole Basic keypad (fix of 0.1.279.5).
- 2026-12-14 v0.1.279.7: page turn back to the whole keypad of old+new page.
- 2026-12-14 v0.1.279.8: top row fixed while zoomed; Account button toggles open/close; Light design F on tool pages (white page, blue heading bars, filled cards).
- 2026-12-14 v0.1.279.8.1: fix, top row drawn above the zoomed tool page (zIndex on wrapper).
- 2026-12-14 v0.1.279.9: zoom resets to 100 % when a page is opened (per-page zoom).
- 2026-12-15 v0.1.280: history chains (operator after = extends the same card), New card chip, Steps with Split here, Merge in Select.


## v0.1.281 (2026-12-16)
- Done: Expand Scientific keyboard (77 two-function keys, SHIFT lock = INV), Menu close tab + tap outside.
- Waiting for phone result: key height, colours, SHIFT behaviour.

## v0.1.282 (2026-12-16)
- Done: Convert page 16 small keys in new colours (C2 + W2).

## v0.1.282.1 (2026-12-16)
- Fixed: Norm/Fix corner label invisible on the amber Norm key (Expand keyboard).

## v0.1.283 (2026-12-16)
- Done: switched-on keys in the Expand keyboard are violet (E2), corner label amber.

## v0.1.285 (2026-12-18)
- Done: Full and Lite zips (Lite = Play Store, no Measure and no handwriting).

## v0.1.286 (2026-12-19)
- Done: Expand keyboard page-turn swipe; Convert small keys solid colours, orange "/", half corners; page words above the answer box with Electrical and Electronics.

## v0.1.287 (2026-12-19)
- Done: K-4 Electrical page (live circuit, house load, needs, tiles), opened by the page word "Electrical".

## v0.1.288 (2026-12-19)
- Done: K-5 first step, the Electronics board (parts, drag and drop, wires, cut, values, live picture), opened by the page word "Electronics".

## v0.1.289 (2026-12-19)
- Done: K-5.1 Undo, zoom and pan, wires follow a turn (Electronics board). v0.1.288.2: Menu word removed from the Expand keyboard.

## v0.1.290 (2026-12-19)
- Done: K-7 tools panel; parts of K-8 (why) and K-9 (probe, flip, pause).

## v0.1.291 (2026-12-19)
- Done: K-6 logic gates and controller board with step program and code.

## v0.1.292 (2026-12-19)
- Done: rest of K-9 (ground marks, junction dots).

## v0.1.293 (2026-12-19)
- Done: examples and damage pictures (part of K-8). K-12 waits for a decision.

## v0.1.294 (2026-12-19)
- Done: K-12 ring of five pages by swipe; open page word amber.

## v0.1.295 (2026-12-19)
- Done: K-16 Basic small keys in sample D colours; K-17 Convert corner keys with amber ground.

## v0.1.296 (2026-12-19)
- Done: K-17 Convert corner keys black with amber sign (v0.1.295.1); K-19 Basic small keys corners a quarter less round.

## v0.1.297 (2026-12-19)
- Done: K-20 Basic small key corners 6.5 dp; K-21 four squares open the chooser of pages (left) and the home menu (right, Convert).

## v0.1.298 (2026-12-19)
- Done: K-23 page word CNC with a place-holder page.

## v0.1.299 (2026-12-19)
- Done: K-24 CNC page first version (demo values); K-26 Share and Download on the full pages; K-27 large Electronics board moved with two fingers.

## v0.1.304 (2026-12-19)
- Done: K-24.1 CNC cut kinds, eight tiles, CNC in the swipe ring.

## v0.1.305 (2026-12-19)
- Done: K-29 download icon on the Convert page box, through the real page export.

## v0.1.306 (2026-12-19)
- Done: K-8 rest: sensors (Pot, LDR, Thermistor) with sliders, two examples, scope panel.
## v0.1.307 (2026-12-19)
- Done: K-6.1 part 1: truth table to circuit (2 and 3 inputs), net tags.
## v0.1.307.1 (2026-12-19)
- Done: board pinch zoom and pan kept away from the page zoom.
## v0.1.308 (2026-12-19)
- Done: board zoom-out/in 0.2x to 4x, line thickness follows zoom.
## v0.1.308.1 (2026-12-19)
- Done: board zoom limit 4x to 10x.
## v0.1.309 (2026-12-19)
- Done: page words under the OneMate row, no arrow on three pages, board handle, board full screen.
## v0.1.310 (2026-12-19)
- Done: PCB step 1.
## v0.1.310.1 (2026-12-19)
- Done: headers fixed, content scrolls.
## v0.1.311 (2026-12-19)
- Done: PCB step 2, auto-route.
## v0.1.312 (2026-12-19)
- Done: PCB step 3, hand routing and layers.
## v0.1.313 (2026-12-19)
- Done: PCB step 4, SVG and rule check; K-10 closed.
## v0.1.314 (2026-12-19)
- Done: item 8a, 555 clock and flip-flop / counter.
- Not done: no thermal relief on planes, no silk text, no solder paste layer. Check the files in a Gerber viewer and with the board maker's own check before ordering.
- Not compiled, not tested on a phone. Version 0.1.315 (versionCode 467).
- CNC page (`ui/CncHome.kt`): the live cut has On, Off and Reset chips (Reset puts the picture back at the start); Router/Laser, the animation switch, the open laser row and the four typed laser values of every row are kept after the app is closed (prefs `onemate_cnc`); a "Reset the four values of this row" button puts the row's own values back.
- Not compiled, not tested on a phone. Version 0.1.316 (versionCode 468).
- `ui/ElectronicsBoard.kt`: the info panel under the board (picked part, tips, Examples/Clear/Truth table/PCB/Tools buttons, examples list, truth table) had a fixed 168 dp height with its own inner scroll, which took the drag and stopped the page. The fixed height and inner scroll are gone; the whole page scrolls, and 96 dp of room is left under the last line.
- Not compiled, not tested on a phone. Version 0.1.316.1 (versionCode 469).
- `ToolHeader` has `onPages`; `PagesButton` (`ui/PageExport.kt`) stands right of the download icon. A tap opens `PageChooserSheet`, which now takes `current` (the open full page, amber) and hangs under the icon at the top right; Back or a tap outside closes it. `CalcScreen` passes `current` from `nav.tool`.
- Not compiled, not tested on a phone. Version 0.1.317 (versionCode 470).
- `pageSwipe` is removed from the Electrical, Electronics and CNC pages: a drag there no longer changes the page. These pages open from the four-square menu or the Back path only.
- Not compiled, not tested on a phone. Version 0.1.317.1 (versionCode 471).
- A calculation continued from a result ("= then + ... =") no longer grows the earlier history card: `extendLine` is null, so every finished result with a sum sign (+ - x /) becomes its own history entry. The rule "only a worked line with a result is saved" (`saveLive`) is unchanged. The chain code stays in the file, switched off.
- Not compiled, not tested on a phone. Version 0.1.318 (versionCode 472).
- Days are 7 / 13 / 19 as the owner wrote them.
- Not compiled, not tested on a phone. Version 0.1.319 (versionCode 473).
# OneMate STATUS v0.1.319.1 (2026-12-19)
Error fix on v0.1.319: the column of page dots at the right of the key block showed in the expanded (full-screen) Scientific keyboard, which is one page. `ui/CalcScreen.kt`: the dots need `!SciUi.full`. The "Menu" word beside S-D stays off (taken away in 0.1.288.2 because it covered the save mark of the answer box). Not compiled, not tested on a phone. versionCode 474.
- Help text updated (no shelf, no swipe).
- Not compiled, not tested on a phone. versionCode 475.
# OneMate STATUS v0.1.321 (2026-12-19)
On top of v0.1.320: item 25 decided by the owner: the download icon of the Convert page is taken away (`ui/KeyPages.kt`; the page export layer stays in the code, unused by a button). Nothing else changed. The owner asked what item 34 and the "28 proposals" are: explained, the three pictures sent again. Not compiled, not tested on a phone. versionCode 476.
- Not in (on purpose): running the machine from the phone, knowing a bit from a photo, listening to the cut. Also not: PDF of the setup sheet (text only), internet updates of maker data, drag order of cuts.
- ALL rules and numbers are demo values. Not compiled, not tested on a phone. versionCode 477.
- NOT in this build: the mouse everywhere (item 40), waiting for the owner's choice of one or two steps.
- Not compiled, not tested on a phone. versionCode 478.
- NOT in this build: the mouse everywhere (item 40), waiting for the owner's choice of one or two steps.
- Not compiled, not tested on a phone. versionCode 479.
- Advanced parts 29 chip thinning and removal rate, 30 thread milling, 31 holding tabs, 32 spoilboard surfacing.
- Not compiled, not tested on a phone. versionCode 480. Mouse (item 40) still not in.
- Electronics: the Examples tile sits in the parts grid just left of Logic (ui/ElectronicsBoard.kt, examplesFitInGrid); the bottom-row Examples button is shown only when the grid has no room or the board is full-screen.
- Not compiled, not tested on a phone. versionCode 481. Mouse (item 40) still not in.
- The board box now has `unzoomedInZoom()` (ui/AppZoom.kt, used in ui/ElectronicsBoard.kt): while the page is zoomed it is shrunk back by the same factor around its middle, so it keeps its 100 % size and the board uses only its own zoom. The rest of the page still takes the full-page zoom. Touches inside the board keep working (the layer transform is part of hit testing).
- Not compiled, not tested on a phone. versionCode 482. Mouse (item 40) still not in.
On top of v0.1.325.1. The owner does not need the thin handle under the Electronics board (it makes the board longer), so it is switched off: `BOARD_PULL_HANDLE = false` in ui/ElectronicsBoard.kt. Set it to true to bring it back; nothing else was removed (the full-screen arrow at the board corner stays).
- Not compiled, not tested on a phone. versionCode 483. New parts (item 45) and mouse (item 40) not in.
- Limits: AC is RMS only (no waveform, no ripple); transformer sides share one zero point; transistors are on/off; 555 has no capacitor timing, so no free-running blinker (use the 555 clock part); no examples were added for the new parts yet.
- Open from the owner (not in this build): 46 file-menu-style tool bar, 47 drag/bend wires, 48 PCB export (SVG, HD PNG/JPG, sections, save and share), 51 app keypad for every value box, 52 refresh the old animations. Existing earlier: 40 mouse.
- Not compiled, not tested on a phone. Bracket balance of SciFull.kt checked.
- Version 0.1.328 (versionCode 485).
- Not compiled, not tested on a phone. Bracket balance checked.
- Version 0.1.329 (versionCode 486).
- Checked: the whole engine folder compiles (kotlinc 2.2.20). UI files NOT compiled, nothing run on a phone. Bracket balance of PcbExport.kt checked.
- Version 0.1.330 (versionCode 487).
- Not compiled, not tested on a phone. Bracket balance checked.
- Version 0.1.331 (versionCode 488).
- Solver and PCB still use only wire end points, so shapes do not change the circuit. Engine compiled with kotlinc; UI not compiled, not tested on a phone.
- Version 0.1.332 (versionCode 489).
- Not compiled, not tested on a phone. Bracket balance checked.
- Version 0.1.332.1 (versionCode 490).
- Not compiled, not tested on a phone. Bracket balance checked. The idea that a read-only box keeps the phone keyboard shut is not tried on a device.
- Version 0.1.333 (versionCode 491).
- Not compiled, not tested on a phone. Bracket balance checked.
- Version 0.1.334 (versionCode 492).
- Not compiled, not tested on a phone. Bracket balance checked 0/0.
- Version 0.1.335 (versionCode 493).
- Not compiled, not tested on a phone. Bracket balance checked 0/0.
- Version 0.1.336 (versionCode 494).
- Not compiled, not tested on a phone. Bracket balance checked 0/0.
- Version 0.1.337 (versionCode 495).
- Tested here: engine compiled with kotlinc; router test on a 10-net board gave all nets joined with 0 rule issues for 2, 4 and 6 layers, inner layers used on 6. UI not compiled, not tested on a phone.
- Version 0.1.338 (versionCode 496).
- Not done: no cap/inductor effect on the controller program timing; the PCB export of POT3 uses the generic 3-pad layout; AC part is still RMS-steady.
- Version 0.1.339 (versionCode 497).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.340 (versionCode 498).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone. The Appliance name box is now narrower.
- Version 0.1.341 (versionCode 499).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone. Cards start folded.
- Version 0.1.342 (versionCode 500).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.343 (versionCode 501).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.344 (versionCode 502).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.345 (versionCode 503).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.346 (versionCode 504).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.346.1 (versionCode 505).
- Tested here: engine numbers by kotlinc, bracket balance 0/0 for the UI. UI not compiled, not tested on a phone.
- Version 0.1.347 (versionCode 506).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.348 (versionCode 507).
- The Running cost card of the sections below still has one price only.
- Version 0.1.349 (versionCode 508).
- Tested here: SlabBill by kotlinc, bracket balance 0/0 for the UI. UI not compiled, not tested on a phone.
- Version 0.1.350 (versionCode 509).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.351 (versionCode 510).
- Tested: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.352 (versionCode 511).
- Tested: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.353 (versionCode 512).
- Not done: transistor gain (hFE; the board's transistor has no gain), non-contact voltage, dB, true waveform, audible beep (a BEEP flag shows on the screen), the meter is not a part you drag on the board.
- Version 0.1.354 (versionCode 513).
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.1 (versionCode 514).
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.2 (versionCode 515).
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.3 (versionCode 516).
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.4 (versionCode 517).
- Tested: bracket balance not needed (text swap only). Not compiled, not tested on a phone.
- Version 0.1.354.5 (versionCode 518).
- Tested: bracket balance not needed (constant and padding edits). Not compiled, not tested on a phone.
- Version 0.1.355 (versionCode 519).
- Not compiled here. Android Studio reported only these 8 errors for 0.1.355; if others appear, send them.
- Version 0.1.355.1 (versionCode 520). Contents otherwise = 0.1.355 (items 74, 75).
- Counted as a UI removal, but small: version 0.1.355.2 (versionCode 521).
- Tested: bracket balance 0/0. Not compiled, not tested on a phone.
- Tested: bracket balance 0/0. Not compiled, not tested on a phone.
- Version 0.1.356 (versionCode 522).
- Tested: bracket balance 0/0. Not compiled, not tested on a phone.
- Version 0.1.357 (versionCode 523).
- Not compiled here, not tested on a phone. Bracket balance 0/0 on the 3 edited files.
- Version 0.1.358 (versionCode 524).
- Not compiled here, not tested on a phone. Bracket balance 0/0 on the 3 files.
- Version 0.1.358.1 (versionCode 525).
Item 86 (Expand keyboard, `ui/SciFullKeys.kt`): corners of all keys halved. One constant `FULL_KEY_R` = 3.5 dp (was 7 dp on the function keys and 8 dp on edit keys, digits, operators, SHIFT) now used by every key.
- Not compiled here, not tested on a phone. Version 0.1.359 (versionCode 526).
Item 87 (Expand keyboard, `ui/SciFullKeys.kt`): the small second-function labels in the key corners are bigger: text 7/8 sp -> 10 sp (function keys, backspace M, edit-key words), corner icons 9 dp -> 11 dp, mouse sign 11 dp. The labels stay fixed to the top right corner, so they grow to the left and downwards.
- Not compiled here, not tested on a phone. Version 0.1.360 (versionCode 527).
