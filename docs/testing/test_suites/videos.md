# Videos

## Recording and playing a video

### Steps

1. Open `VIDEO` and disable `Include Audio` in quick settings.
2. Tap the red recording button.
3. Record a moving object.
4. Stop recording.
5. Tap the thumbnail of the new video.
6. Tap `Play` and play the video to the end.
7. Exit Gallery, switch to `CAMERA`, take a photo, and open it.

### Expected Result

- Recording starts and stops when the corresponding buttons are tapped.
- A thumbnail of the new video appears after recording finishes.
- The video plays successfully and shows the recorded scene.
- After returning to `CAMERA`, the photo is saved and opens successfully.

---

## Pausing and resuming video recording

### Steps

1. Open `VIDEO` and start recording the first scene.
2. Tap `Pause` and point the camera at a different object. Verify that the recording timer does not advance.
3. Before tapping `Resume`, remove that object from the frame and point the camera at a new scene. Resume recording.
4. Stop recording and play the file.
5. Exit the player and Gallery. Record a second video, tap `Pause`, and stop recording without tapping `Resume`. Open and play the second file.

### Expected Result

- The recording timer does not advance while recording is paused.
- The first video contains the scenes recorded before pausing and after resuming. The object visible only during the pause does not appear in the video.
- Stopping while paused saves a separate video that plays successfully.

---

## Muting and unmuting audio during a single recording

### Preconditions

- `Include Audio` is enabled in `VIDEO`. Camera has microphone permission.

### Steps

1. Start recording. Once the recording timer starts, say a short phrase.
2. Tap `Mute audio`, wait for the muted audio indicator, and say a different phrase.
3. Tap `Unmute audio`, wait for the enabled audio indicator, and say a third phrase.
4. Stop recording and play the video.

### Expected Result

- A single playable video is saved.
- The phrases spoken before muting and after unmuting are audible. The phrase spoken while muted is not audible.

---

## Changing video quality with EIS enabled

### Preconditions

- At least two `Video Quality` options and the `Enable EIS` toggle are available for the selected camera in `VIDEO`.

### Steps

1. Open quick settings in `VIDEO`. Select one quality option and turn on `Enable EIS`.
2. Close the panel, record a short video, and play it. Record the file resolution shown in `File Details`.
3. Return to `VIDEO` using the same camera. Select a different quality option in quick settings. If a quality warning appears, record its text.
4. Close the panel, record and play the second video. Compare the resolutions in `File Details` with the selected quality options, taking file orientation into account. If Camera warns that the selected quality is unavailable, record the actual resolution and warning text.

### Expected Result

- Both videos play successfully. `File Details` displays the actual resolution of each file.
- The resolution matches the selected quality when that quality is supported.

---

## Taking a photo while recording video

### Preconditions

- Photo capture during video recording is available for the selected camera and `Video Quality` setting.

### Steps

1. Start video recording and wait for the recording timer to advance.
2. Tap the photo capture button to the right of the stop button. Verify that the recording timer continues to advance.
3. Continue recording, then stop.
4. Open both newly created files.

### Expected Result

- A photo and a video are saved as separate files.
- Recording continues after the photo is taken until Stop is tapped.
- Both files open successfully.

---

## Preventing mode changes during video recording

### Steps

1. Open `VIDEO` and start recording.
2. Swipe across the viewfinder toward the adjacent mode. If the `CAMERA` tab is visible, tap it.
3. Open quick settings using Settings. If `More Settings` is visible, tap it. Verify that a separate settings screen does not open and recording continues.
4. Stop recording and open the file.
5. Switch to `CAMERA`.

### Expected Result

- The mode does not change during recording.
- `More Settings` does not open during recording.
- The video plays successfully, and mode switching is available after recording stops.
