# Launch and Permissions

## Launching Camera from the home screen

### Steps

1. Tap the Camera icon on the Android home screen.
2. Point the camera at one object, then at another.
3. Check the selected mode tab and the main action button for that mode.

### Expected Result

- The Camera viewfinder opens.
- The second object appears on the screen.
- The controls correspond to the active mode.

---

## Switching between camera modes

### Steps

1. Open Camera and select `CAMERA` if another mode is active.
2. Switch to `QR SCAN`.
3. Switch to `NIGHT` if available. If `HDR` is available, check it separately.
4. Return to `CAMERA`.
5. Switch to `VIDEO`.
6. Return to `CAMERA`, take a photo, and open it using the thumbnail.

### Expected Result

- The selected mode is highlighted after each switch.
- In `QR SCAN`, the scanning area and scanner controls are displayed.
- The photo capture button is available in `CAMERA` and other available photo modes.
- The recording button is available in `VIDEO`.
- After returning to `CAMERA`, the photo is saved and opens successfully.

---

## Returning to Camera after minimizing the app

### Steps

1. Open `CAMERA` and point the camera at an object.
2. Minimize the app.
3. Open Camera again.
4. Point the camera at a different object and check that it appears on the screen.
5. Take a photo and open it using the thumbnail.

### Expected Result

- After returning to Camera, the viewfinder updates to show the second object.
- The new photo is saved and opens successfully. It shows the second object.

---

## Recording video without microphone permission

### Preconditions

- Camera does not have microphone permission.
- `Include Audio` is enabled.
- A media metadata viewer is installed that can display the audio and video tracks in an MP4 file.

### Steps

1. Switch to `VIDEO` and tap the recording button.
2. If Android requests microphone permission, deny it.
3. In Camera's `Audio permission required` dialog, tap `Cancel`. Verify that recording does not start and no new file appears.
4. Tap the recording button again. If Android requests permission again, deny it. In the `Audio permission required` dialog, select `Disable Audio`.
5. Wait for recording to start. Stop recording and play the new video. Check the list of tracks in the MP4 file using a metadata viewer.

### Expected Result

- Recording does not start after tapping `Cancel`.
- Recording starts without microphone access after selecting `Disable Audio`.
- The file plays successfully and contains no audio track.

---

## Revoking location permission

### Preconditions

- `Geo-tagging` is enabled in `CAMERA`, and location permission has been granted.

### Steps

1. Close Camera.
2. Revoke Camera's location permission in Android settings.
3. Open Camera.
4. Check the state of `Geo-tagging` in the `CAMERA` quick settings.
5. Take a photo.
6. Tap `Geo-tagging` in quick settings. Grant location permission and verify that the setting is enabled.

### Expected Result

- Camera does not request location permission on launch.
- `Geo-tagging` remains disabled until permission is granted again.
- A photo can still be taken. Re-enabling `Geo-tagging` triggers a permission request.
