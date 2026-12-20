# Settings

## Opening More Settings and returning to quick settings

### Steps

1. Open the quick settings panel in `CAMERA`.
2. Tap `More Settings`.
3. Check the title and settings groups.
4. Tap the Back arrow on the settings screen.
5. Reopen the quick settings panel if it is closed, then close it.

### Expected Result

- The `More Settings` screen opens.
- The General, Photo, Video, and Storage groups are available.
- The quick settings panel is available after returning.
- The viewfinder is available after closing the panel.

---

## Availability of photo and video settings

### Steps

1. Open `More Settings` from `CAMERA`.
2. Check the General group.
3. Check the Photo group.
4. Check the Video group.
5. Check Storage.

### Expected Result

- General displays `Gyroscope Suggestions` and `Camera Sounds`.
- Photo displays `Save image as previewed`, `Image Quality`, `Use highest photo resolution`, and `Remove EXIF data after capture`. If ZSL is supported, `Enable Zero Shutter Lag` is available.
- Video displays `Save video as previewed`.
- Storage displays `Storage Location` with the current folder.

---

## Saving selfies with Save image as previewed enabled and disabled

### Preconditions

- An object with readable text or an asymmetrical image (e.g., a book, product packaging, or a piece of paper with writing on it) is available to determine whether a saved photo is mirrored.

### Steps

1. Enable `Save image as previewed` in `More Settings`.
2. Return to `CAMERA`, switch to the front camera, and note the orientation of the image or text in the viewfinder.
3. Take a photo and open it using the thumbnail.
4. Compare the orientation of the details with the viewfinder.
5. Exit Gallery and disable `Save image as previewed` in `More Settings`.
6. Return to the same camera. Take and open a second photo. Compare its orientation with the actual object.

### Expected Result

- With the setting enabled, the saved photo matches the mirrored viewfinder image.
- With the setting disabled, the saved photo is not mirrored.
- Both photos open successfully and reflect the respective settings.

---

## Boundary values for Image Quality

### Steps

1. Open `More Settings`.
2. Set `Image Quality` to the minimum allowed value (1). Tap `Done`, close and reopen the settings, and verify the value.
3. Return to the camera, take a photo, and open it.
4. Repeat the check with the maximum allowed value (100).
5. Repeat the check with any value between the boundaries.

### Expected Result

- Both boundary values and the selected intermediate value are retained.
- A photo is saved and opens successfully after each change.

---

## Invalid Image Quality value after deleting a digit

### Steps

1. In `More Settings`, save a valid two-digit `Image Quality` value ending in zero. Note the value.
2. Delete the first digit so that only 0 remains in the field.
3. Tap `Done` and compare the value with the saved value.
4. Return to the camera, take a photo, and open it.
5. Exit Gallery, open `More Settings` again, and clear the `Image Quality` field completely. Tap `Done` and compare the value with the saved value again.
6. Return to the camera, take a photo, and open it.

### Expected Result

- Neither zero nor an empty value is saved. The previously saved value is restored after each attempt.
- Photos are saved and open successfully after both attempts.

---

## Retaining Image Quality when leaving settings in different ways

### Steps

1. In `More Settings`, enter a new valid `Image Quality` value and exit using the Back arrow without tapping `Done`.
2. Reopen the settings and verify the value.
3. Enter another valid value and exit using the system Back action. If the first Back action only closes the keyboard, use Back again.
4. Reopen the settings and verify the value. Enter a new valid value and minimize the app without tapping `Done`.
5. Return to Camera and verify the last entered value.
6. Exit the settings, take a photo, and open it.

### Expected Result

- The last valid value is retained regardless of how the settings are closed.
- The photo is saved and opens successfully after the changes.

---

## Rejecting Image Quality values outside the 1-100 range

### Steps

1. In `More Settings`, save any valid `Image Quality` value and note it.
2. Select the entire value and attempt to paste a number greater than 100.
3. Tap `Done`, exit the settings, and reopen them. Compare the value with the saved value.
4. Repeat the attempt using a value below the minimum of 1 and check the saved value again.
5. Return to the camera, take a photo, and open it.

### Expected Result

- Values outside the 1-100 range are not saved.
- The original valid value remains unchanged after both attempts.
- The photo is saved and opens successfully.

---

## Capturing photos at the highest resolution

### Preconditions

- Multiple photo resolutions are available for the selected camera, mode, and `Aspect Ratio`.

### Steps

1. Disable `Use highest photo resolution`.
2. Take a photo and record its width and height from `File Details`.
3. Enable the setting. Do not change the camera, mode, or `Aspect Ratio`.
4. Take a second photo of the same scene. Compare the width and height of the images in pixels.

### Expected Result

- Both photos are saved with the correct aspect ratio.
- With the setting enabled, the photo is saved at a higher resolution while maintaining the same aspect ratio.

---

## Mirroring videos independently of photos

### Preconditions

- An object with readable text is available to distinguish a mirrored image from a non-mirrored image.

### Steps

1. Enable `Save image as previewed` and disable `Save video as previewed`.
2. Take a photo and record a video of the same scene using the front camera.
3. Open both files and compare the orientation of the text.
4. Exit Gallery and open `More Settings`. Enable `Save video as previewed` and verify that `Save image as previewed` remains enabled. Disable the photo setting and verify that the video setting remains enabled.
5. Return to the front camera. Take a second photo, switch to `VIDEO`, and record a second video with the same text in the frame.
6. Open the second photo and play the second video. Compare the orientation of the text in both files with the actual object.

### Expected Result

- Only the photo is mirrored in the first pair, and only the video is mirrored in the second pair.
- Changing one toggle does not affect the other.
- All four files open successfully.

---

## Default settings after clearing app data

### Steps

1. Clear Camera's app data in Android settings.
2. Open Camera and grant the requested permission.
3. Check `CAMERA` quick settings and `More Settings` before changing any settings.
4. Switch to `VIDEO` and `QR SCAN`.
5. Check the settings for each mode.

### Expected Result

- `Image Quality` = 95, `Timer` = `Off`, `Focus Timeout` = `5s`, `Aspect Ratio` = 4:3, Grid is off, and `Geo-tagging` is disabled.
- `Camera Sounds`, `Remove EXIF data after capture`, and both Save as previewed settings are enabled. `Gyroscope Suggestions`, `Use highest photo resolution`, and `Wait for Focus Lock` are disabled.
- In `QR SCAN`, `QR Code` is selected and scanning of all formats is disabled. In `VIDEO`, `Include Audio` is enabled subject to microphone permission.
