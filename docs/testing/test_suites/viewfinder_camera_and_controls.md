# Viewfinder, Camera, and Controls

## Switching between the rear and front cameras in CAMERA mode

### Steps

1. Select `CAMERA`. Switch to the rear camera if the front camera is active.
2. Tap the camera switch button to the left of the photo capture button.
3. Verify that the object in front of the front camera is visible.
4. Switch back to the rear camera.
5. Repeat the switch in both directions.

### Expected Result

- The viewfinder displays the image from the selected camera after each switch.
- The photo capture button remains available.
- `CAMERA` remains the active mode.

---

## Switching between the rear and front cameras before recording video

### Steps

1. Select `VIDEO`. Switch to the rear camera if the front camera is active.
2. Switch to the front camera.
3. Switch back to the rear camera.
4. Check the recording button.

### Expected Result

- The viewfinder displays the image from the selected camera.
- `VIDEO` remains active.
- The recording button is available. Switching cameras does not start recording.

---

## Adjusting zoom using the zoom control

### Steps

1. Open `CAMERA` and point the device at a stationary object. Note the initial zoom level and keep the device in the same position.
2. Tap the viewfinder. Increase the zoom using the control on the right. If the control disappears, tap the viewfinder again.
3. Check the displayed zoom level and framing.
4. Decrease the zoom.
5. Restore the initial zoom level.

### Expected Result

- Increasing the zoom raises the displayed zoom value and narrows the visible area.
- Decreasing the zoom lowers the displayed zoom value and widens the visible area.
- Restoring the initial zoom level restores the original framing if the device has not moved.

---

## Adjusting zoom after switching cameras

### Preconditions

- Zoom is available on both the rear and front cameras in `CAMERA`.

### Steps

1. Select the rear camera in `CAMERA`. Tap the viewfinder and adjust the zoom using the control.
2. Switch to the front camera and wait for its image to appear.
3. Tap the viewfinder and adjust the front camera's zoom.
4. Switch back to the rear camera, wait for its image to appear, and adjust the zoom again.

### Expected Result

- Zoom changes for the active camera.
- The viewfinder and displayed zoom values correspond to the range supported by the active camera.
- Adjusting zoom does not change the active photo mode.

---

## Opening and closing the quick settings panel

### Steps

1. Open `CAMERA`.
2. Tap the arrow at the top of the screen.
3. Check the available settings.
4. Close the panel using the system Back action.
5. Open the panel again.

### Expected Result

- The panel opens over the viewfinder.
- `Wait for Focus Lock`, `Focus Timeout`, `Timer`, and `More Settings` are available.
- The panel can be closed and reopened without changing the camera mode.

---

## Changing Wait for Focus Lock

### Steps

1. Open quick settings in `CAMERA`. If `Wait for Focus Lock` is enabled, disable it.
2. Enable `Wait for Focus Lock`.
3. Close and reopen the panel.
4. Verify that the setting is enabled.
5. Disable `Wait for Focus Lock`.
6. Close and reopen the panel.

### Expected Result

- The toggle changes state each time it is tapped.
- The last selected state is displayed when the panel is reopened.

---

## Selecting a Focus Timeout value

### Steps

1. Open quick settings in `CAMERA`.
2. Open the `Focus Timeout` list and check the available options.
3. Select any duration other than `Off`. Verify that the selected value is displayed in the setting row.
4. Open the list again and select `Off`.
5. Close and reopen the panel.

### Expected Result

- The available options are `Off`, `3s`, `5s`, `8s`, and `10s`.
- The selected duration is displayed in the setting row.
- After selecting `Off` and reopening the panel, `Off` is displayed.

---

## Enabling and disabling the grid

### Steps

1. Open `CAMERA` and the quick settings panel.
2. Select any grid option other than Off.
3. Close the panel and check the viewfinder.
4. Take a photo and open it.
5. Return to `CAMERA`.
6. Open quick settings again and cycle through the Grid options until the grid is disabled. Close the panel.

### Expected Result

- When the grid is enabled, its lines appear over the viewfinder.
- The saved photo contains no grid lines.
- The lines disappear when the grid is disabled.

---

## Switching flash modes

### Steps

1. Select `CAMERA`. Switch to the rear camera if the front camera is active.
2. Open quick settings.
3. Select Auto using the flash icon.
4. Check the displayed state of the icon.
5. Switch back to Off.

### Expected Result

- When Auto is selected, the flash icon indicates automatic flash.
- When Off is selected, the flash icon indicates that flash is disabled.
- Photo capture remains available.

---

## Taking photos with and without the timer

### Preconditions

- There is at least one photo in Gallery.

### Steps

1. Open Gallery, note the most recent photo, and return to the camera.
2. In quick settings, select any `Timer` value other than `Off`. Check the selected value and close the panel.
3. Tap the photo capture button. Wait for the countdown to finish.
4. Open Gallery and verify that exactly one new photo appears before the previously most recent photo. Open it and return to the camera.
5. Select `Off` in quick settings and close the panel.
6. Take another photo and open it.

### Expected Result

- The selected duration is displayed in the `Timer` setting row.
- No new photo appears before the countdown finishes. Exactly one photo is saved when it finishes.
- With `Timer` set to `Off`, the photo is taken without a countdown and opens successfully.

---

## Switching modes while minimizing Camera

### Steps

1. Open Camera. Switch to `CAMERA` if another mode is active.
2. Tap the `VIDEO` tab and immediately minimize the app.
3. Return to Camera.
4. Check the active mode: `CAMERA` displays the photo capture button, and `VIDEO` displays the recording button.
5. If `CAMERA` is still active, select `VIDEO`. Record and play a video.
6. Return to `CAMERA`, take a photo, and open it.

### Expected Result

- After returning, either `CAMERA` or `VIDEO` is active. The selected tab, viewfinder, and controls match the active mode.
- Video recording and playback are available.
- Photo capture is available after switching to `CAMERA`.

---

## Switching between the rear and front cameras in NIGHT mode

### Preconditions

- `NIGHT` is available on both the rear and front cameras.

### Steps

1. Open `NIGHT`. Switch to the rear camera if the front camera is active.
2. Take a photo and open it using the thumbnail. Return to the camera.
3. Switch to the front camera and wait for its image to appear.
4. Take a photo and open it using the thumbnail.

### Expected Result

- `NIGHT` remains selected when switching cameras, and the front camera image appears in the viewfinder.
- Photos from both cameras are saved and open successfully.

---

## Zoom and exposure compensation after switching modes

### Preconditions

- The selected camera supports zoom and exposure adjustment in `CAMERA` and `VIDEO`.

### Steps

1. In `CAMERA`, tap the viewfinder to show the controls. Adjust the zoom and exposure.
2. Switch to `VIDEO` and wait for the camera image to appear. Tap the viewfinder and adjust both controls.
3. Return to `CAMERA`.
4. Tap the viewfinder to show the controls again. Check the minimum and maximum values of each control.
5. Take a photo and open it.

### Expected Result

- The controls are available in the supported modes.
- The values stay within their supported ranges.
- The photo is saved and opens successfully.

---

## Switching to NIGHT with Zero Shutter Lag enabled

### Preconditions

- `NIGHT` is available for the selected camera. `Enable Zero Shutter Lag` is available in `More Settings`.

### Steps

1. In `CAMERA`, open `More Settings` and turn on `Enable Zero Shutter Lag`.
2. Return to the camera, take a photo, and open it. Exit Gallery.
3. Switch to `NIGHT` and wait for the camera image to appear.
4. Take a photo and open it.
5. Exit Gallery, return to `CAMERA`, and verify in `More Settings` that `Enable Zero Shutter Lag` is still enabled. Take and open another photo.

### Expected Result

- Camera does not close when switching to `NIGHT`, and the viewfinder updates.
- Photos taken in `NIGHT` and `CAMERA` are saved and open successfully.
- The selected ZSL setting is retained after returning to `CAMERA`.

---

## Grid options and saving photos without grid lines

### Steps

1. In `CAMERA`, open quick settings and select the 3x3 grid.
2. Close the panel. Check the grid lines in the viewfinder, take a photo, and verify that the saved photo has no grid lines. Exit Gallery.
3. Repeat steps 1 and 2 for the 4x4 and golden ratio grids.
4. Open quick settings, disable Grid, and close the panel.

### Expected Result

- Each grid matches the selected option and is visible only in the viewfinder.
- The saved photos contain no grid lines.
- The lines disappear when Grid is set to Off.

---

## Focusing on near and distant objects

### Preconditions

- The camera supports tap-to-focus. Two objects with visible details are available to identify which object is in focus.

### Steps

1. In `CAMERA`, frame two high-contrast objects at different distances. Keep the device still.
2. Tap the nearer object, wait for the image to stabilize, and take a photo.
3. Without changing the scene, repeat for the distant object.
4. Open both photos, zoom in, and compare the sharpness of the objects.

### Expected Result

- The focus indicator corresponds to the point tapped.
- The nearer object looks sharper in the first photo, and the distant object looks sharper in the second.

---

## Canceling the timer by tapping the capture button again

### Preconditions

- There is at least one photo in Gallery.

### Steps

1. Open Gallery, note the most recent photo, and return to the camera. In quick settings, select a `Timer` duration long enough to cancel the countdown and close the panel.
2. Start the countdown using the photo capture button.
3. Tap the button again before the countdown finishes.
4. Wait until the original timer duration has elapsed. Open Gallery and verify that the most recent photo has not changed. Return to the viewfinder.
5. Start the countdown again and let it finish. Open Gallery and verify that exactly one new photo appears. Open it.

### Expected Result

- The first countdown is canceled and no new file appears.
- The controls return to their normal state.
- The second countdown produces exactly one photo.

---

## Canceling the timer by minimizing Camera

### Preconditions

- There is at least one photo in Gallery.

### Steps

1. Open Gallery, note the most recent photo, and return to the camera. In quick settings, select a `Timer` duration long enough to cancel the countdown and close the panel.
2. Start the countdown and minimize the app before it finishes.
3. Wait until the original timer duration has elapsed.
4. Return to Camera. Open Gallery and verify that the most recent photo has not changed. Return to the viewfinder.
5. Open quick settings, check the selected `Timer` duration, and close the panel.
6. Start the countdown again and let it finish. Open Gallery and verify that exactly one new photo appears. Open it.

### Expected Result

- The countdown is canceled in the background, and no new photo is created.
- The camera works after returning to the app and retains the selected `Timer` value.
- Exactly one photo is saved when the new countdown finishes.

---

## Retaining the timer setting across mode changes and app relaunches

### Steps

1. In `CAMERA` quick settings, select any `Timer` value other than `Off`, note it, and close the panel.
2. Switch to `VIDEO`, then `QR SCAN`. Check the main action button in each mode.
3. Return to `CAMERA` and check the selected duration.
4. Close Camera from the recent apps screen and reopen it.
5. Check the `Timer` value, close the panel, start the countdown, and open the new photo.

### Expected Result

- The main action button in `VIDEO` and `QR SCAN` has no timer indicator.
- The selected duration is retained after returning to `CAMERA` and relaunching the app.
- The photo is saved after the countdown finishes and opens successfully.
