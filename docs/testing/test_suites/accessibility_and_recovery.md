# Accessibility and Recovery

## TalkBack and settings with multiple selectable values

### Preconditions

- TalkBack is enabled.

### Steps

1. In `CAMERA`, switch to the rear camera if the front camera is active. Swipe right with one finger until TalkBack announces `Settings`. Double-tap the screen to open quick settings.
2. Swipe right to find Flash. Double-tap the screen, listen to the newly selected state, and repeat for the other available options.
3. Find Grid in the same way. Double-tap to cycle through all four options and listen to which option is selected.
4. Find Aspect Ratio, double-tap the screen, and listen to the selected aspect ratio.
5. Close the panel. Swipe with one finger to find the photo capture button. Double-tap the screen to take a photo. Find the thumbnail and open the photo in the same way.

### Expected Result

- TalkBack announces the current Flash and Grid settings, not just their names.
- The selected aspect ratio is announced.
- A photo can be taken and opened using TalkBack.

---

## Returning to Camera after minimizing the app from More Settings

### Steps

1. Take a photo. Open it using the thumbnail and return to the camera.
2. Open quick settings and tap `More Settings`.
3. Minimize the app, then return to Camera.
4. Return to the viewfinder and open the previous photo using the thumbnail.
5. Exit Gallery, take a photo of a different scene, and open it using the new thumbnail.

### Expected Result

- The photo taken before minimizing the app can still be opened.
- The viewfinder updates after returning to the camera.
- The new photo is saved, opens successfully, and shows the new scene.

---

## Switching camera modes using TalkBack

### Preconditions

- TalkBack is enabled.

### Steps

1. Open Camera. Switch to `CAMERA` if another mode is active. Swipe right with one finger until TalkBack focuses on the `VIDEO` tab. Do not double-tap it yet.
2. Verify that the photo capture button is still available in `CAMERA`.
3. Move focus back to `VIDEO` and double-tap the screen.
4. Verify that TalkBack can locate the recording button and that `VIDEO` is selected.
5. Select `CAMERA` in the same way. Verify that the photo capture button is available again.

### Expected Result

- Moving accessibility focus does not switch the mode.
- The recording button becomes available after double-tapping `VIDEO`, and the photo capture button becomes available after selecting `CAMERA`.
