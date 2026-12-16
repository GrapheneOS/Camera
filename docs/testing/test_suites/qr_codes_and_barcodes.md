# QR Codes and Barcodes

## Opening the scanner and returning to photo mode

### Steps

1. Open `CAMERA`.
2. Switch to `QR SCAN`.
3. Check the scanning area and available controls.
4. Return to `CAMERA`.
5. Take a photo.

### Expected Result

- `QR SCAN` displays the central scanning area.
- The main button controls the flashlight on supported cameras. The regular photo capture button is not displayed.
- A photo can be taken after returning to `CAMERA`.

---

## Switching between manual format selection and scanning all formats

### Steps

1. Open `QR SCAN` in manual format selection mode.
2. Note which format toggles are enabled.
3. Tap `A` in the lower-left corner to enable scanning of all formats.
4. Tap `X` in the lower-left corner to return to manual selection. Compare the toggle states with step 2.

### Expected Result

- Manual mode displays the `QR Code`, `Data Matrix`, `Aztec Code`, and `PDF 417` toggles, as well as a separate `More Options` button.
- When scanning all formats, the format toggles and `More Options` are hidden. The scanning area remains visible.
- After returning to manual mode, the same formats are enabled as before the switch.

---

## Canceling changes in More Options

### Steps

1. Open `QR SCAN`. If scanning of all formats is enabled, tap `X`. Leave at least one format enabled in the top row and tap `More Options`.
2. Select any format in the list. Note whether its checkbox is selected.
3. Change its state by selecting or clearing the checkbox.
4. Tap `Cancel`.
5. Open `More Options` again and check the same format.

### Expected Result

- The dialog displays additional formats and the `Cancel` and `OK` buttons.
- The list contains `CODABAR`, `CODE_39`, `CODE_93`, `CODE_128`, `EAN_8`, `EAN_13`, `ITF`, `MAXICODE`, `RSS_14`, `RSS_EXPANDED`, `UPC_A`, `UPC_E`, and `UPC_EAN_EXTENSION`.
- After canceling, the format has the same selection state as before the change.

---

## Applying an additional scanning format

### Preconditions

- Two codes with known contents are available: one in a format from the top row and another in a format from `More Options`.

### Steps

1. In `QR SCAN`, switch to manual selection and enable the format of the first code. In `More Options`, verify that the second code's format is not selected.
2. Select the second code's format and tap `OK`.
3. Open `More Options` again and verify that the format is selected.
4. Close the dialog using `Cancel` without making changes. Present the second code to the scanner.
5. Compare the result with the original code contents. Remove the code from the frame and close the result screen.
6. Present the first code to the scanner.
7. Compare the result with the known contents of the first code.

### Expected Result

- The additional format remains selected after saving.
- Both codes are recognized and return their respective contents.

---

## Scanning a QR code containing known text

### Preconditions

- A QR code containing known text is available.

### Steps

1. Open `QR SCAN` and enable `QR Code` if it is disabled.
2. Position the code in the central scanning area.
3. Compare the result with the original text.
4. Remove the QR code from the frame and close the result.
5. Return to `CAMERA`.

### Expected Result

- The scanner displays a result containing the original text.
- Scanning is available again after closing the result.
- The user can return to `CAMERA` without relaunching the app.

---

## Preventing an empty selection of formats

### Preconditions

- A readable code in one of the formats listed in `More Options` is available.

### Steps

1. In `QR SCAN`, switch to manual selection. Leave one format enabled in the top row. In `More Options`, clear all checkboxes and tap `OK`.
2. Attempt to disable the remaining format in the top row.
3. In `More Options`, select the prepared code's format and tap `OK`.
4. Disable the format in the top row.
5. In `More Options`, clear the last checkbox and tap `OK`.
6. Open `More Options` again and check the checkbox. Close the dialog and present the prepared code to the scanner.

### Expected Result

- The last enabled format in the top row cannot be disabled.
- Attempting to apply an empty selection displays a warning.
- The additional format remains selected, and the prepared code is recognized.

---

## Scanning an inverted QR code and a disabled format

### Preconditions

- A standard and an inverted QR code containing the same text are available, along with a code in another format listed in `More Options`.

### Steps

1. In manual `QR SCAN` mode, leave only `QR Code` enabled. Scan the standard QR code, note the text, remove the code, and close the result.
2. Scan the inverted QR code and compare the text.
3. Remove the QR code from the frame and close the result.
4. Present the code in the disabled format. Hold it in front of the scanner and check whether a result appears. Note how long the code was held there.
5. Remove the code. Select its format in `More Options`, tap `OK`, and present the same code again at the same distance and under the same lighting. If the code is not recognized immediately, wait for the same duration as in step 4.

### Expected Result

- The standard and inverted QR codes return the same text.
- The code in the disabled format is not recognized during the observation period.
- After enabling the format, the same code is recognized and the result matches its contents.

---

## Binary display of arbitrary QR code bytes without ECI

### Preconditions

- A QR code encoded in Byte mode without ECI, with known original bytes, and a local text editor are available. To check line wrapping, use a code whose bytes span more than one line in `Binary`.

### Steps

1. Scan the QR code.
2. Open `Binary`.
3. Compare the HEX output with the original bytes, including spaces and line breaks.
4. Tap `Copy` and paste the HEX output into the local text editor.
5. Return to Camera. On the result screen, open `UTF-8`, then open `Binary` again.

### Expected Result

- `Binary` displays the original bytes in the correct order. A full line contains eight bytes; groups of four bytes on the same line are separated by two spaces when additional bytes follow the group.
- The displayed HEX output is pasted into the editor.
- Switching between `UTF-8` and `Binary` does not change the HEX output.

---

## Binary display of Data Matrix without ECI

### Preconditions

- A Data Matrix code without ECI with known original bytes, a standard QR code containing known text, and a local text editor are available.

### Steps

1. In `QR SCAN`, switch to manual selection and enable `Data Matrix` if it is disabled.
2. Scan the Data Matrix code.
3. Open `Binary` and compare the HEX output with the original bytes.
4. Tap `Copy`, paste the value into the local text editor, and compare the HEX output.
5. Return to Camera, remove the Data Matrix code from the frame, and close the result. Enable `QR Code` if it is disabled and scan the prepared QR code.

### Expected Result

- The original bytes of the Data Matrix code are displayed. The same HEX output is pasted into the editor.
- Scanning the QR code opens a new result containing its original text.

---

## UTF-8, Binary, and Share

### Preconditions

- A QR code with known text and expected HEX output, a local text editor, and a test app that receives text through `Share` without transmitting it over the network are available.

### Steps

1. Scan the QR code.
2. In `UTF-8`, compare the displayed text with the original text, tap `Copy`, and check the text pasted into the local editor. Return to Camera.
3. Open `Binary`, copy the HEX output, and check the value pasted into the editor. Return to Camera.
4. Tap `Share`, select the test app, and compare the received HEX output. Return to Camera.
5. Select `UTF-8` and repeat `Share` using the same app. Compare the received text with the displayed text and return to Camera.
6. Remove the QR code from the frame and close the result.

### Expected Result

- `UTF-8` displays the original text, and `Binary` displays the expected HEX output.
- In both tabs, `Copy` and `Share` pass the displayed value.
- Scanning is available again after closing the result.

---

## Recognizing codes only within the scanning area

### Preconditions

- Two QR codes containing different known text are available. No other codes are in the frame.

### Steps

1. Open `QR SCAN`. Verify that the first QR code is recognized in the center. Remove it from the frame and close the result.
2. Position the first code entirely outside the central square. Hold it still for a recorded observation period.
3. Move the code entirely inside the square.
4. Remove the first code from the frame and close the result. Position the second code inside the square.

### Expected Result

- No result appears during the observation period in step 2 while the code is entirely outside the square.
- The original text is recognized within the central scanning area.
- After closing the result, the second code is recognized with its own text.
