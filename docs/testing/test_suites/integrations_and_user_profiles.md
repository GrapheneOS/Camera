# Integrations and User Profiles

## Sharing the selected file

### Preconditions

- There are two different photos and two different videos in Gallery.
- A third-party app is installed that can receive photos and videos through the system `Share` menu and display the received files without publishing them or sending them to other users.

### Steps

1. Open an earlier photo in Gallery. Note its contents.
2. Tap `Share` and select the local test app.
3. Open the received photo and compare it with the photo selected in Gallery.
4. Return to Gallery. Open an earlier video, tap `Share`, and select the same app.
5. Play the received video and compare the scene with the video selected in Gallery.

### Expected Result

- The receiving app opens the selected photo, not the most recently taken photo.
- The receiving app plays the selected video, not an adjacent video.

---

## Passing the selected photo to an editor through Edit with

### Preconditions

- There are two different photos in Gallery.
- A photo editing app is installed that is listed when selecting `Edit with` in Gallery.

### Steps

1. Open the first photo and select `Edit with` from the additional menu.
2. Select the test editor and verify that the first photo opens in it.
3. Close the editor without saving any changes.
4. Open the second photo in Gallery. Select `Edit with` again and choose the same editor. Verify that the second photo opens, then close the editor without saving any changes.
5. Return to Gallery and open both photos.

### Expected Result

- An editor can be selected through `Edit with`. The currently open photo is passed to the editor each time.
- After exiting the editor without saving, both photos remain in Gallery and look the same as before the test.

---

## Returning to VIDEO_CAMERA after deleting the only video

### Preconditions

- Gallery contains at least one photo and exactly one video that can be deleted.
- A third-party app is installed that can launch Camera directly in video mode (`VIDEO_CAMERA`).

### Steps

1. Launch Camera from the test app. Verify that `VIDEO` is available without tabs for switching modes.
2. Open Gallery in this session. Select the video and confirm deletion using `Delete`.
3. Return to the viewfinder and check the thumbnail area.
4. Exit the video mode launched from the other app. Open Camera and find the photo in Gallery.

### Expected Result

- After deleting the only video, the mode tabs do not appear, and a photo does not replace the video thumbnail.
- The photo remains accessible in the regular Gallery.

---

## Opening a link from a QR code on a locked device

### Preconditions

- The device is configured to unlock using a PIN, password, or pattern.
- The QR code scanner is available from the lock screen.
- A QR code containing a known link is available.
- A third-party app is installed that can receive links through `Open with` without opening them online.

### Steps

1. Lock the device.
2. Open the QR code scanner from the lock screen.
3. Scan the prepared QR code.
4. Tap `Open with`.
5. Cancel the device unlock prompt.
6. Verify that the third-party app does not open.
7. Tap `Open with` again. If the result screen has closed, scan the QR code again first.
8. Unlock the device.
9. Select the third-party app and check the received link.

### Expected Result

- Tapping `Open with` prompts the user to unlock the device.
- If unlocking is canceled, the third-party app does not open.
- After successfully unlocking the device, a third-party app can be selected.
- The selected app receives the link contained in the QR code.

---

## Isolation of photos and settings between user profiles

### Preconditions

- Camera is installed in both the Owner and Secondary profiles, with the same app version in each.

### Steps

1. In Owner, save any valid `Image Quality` value, note it, and take a photo.
2. Switch to Secondary. Open Camera and verify that the photo from Owner is inaccessible.
3. In Secondary, save a different valid `Image Quality` value, note it, and take a different photo.
4. Return to Owner. Verify that its photo is available in Gallery but the new photo from Secondary is not. Check `Image Quality` in `More Settings`.
5. Repeat the check in Secondary: its photo is available, but the photo from Owner is not visible. Check the setting.

### Expected Result

- Each profile can access its own photo but cannot see the other profile's photo.
- Each profile retains its own `Image Quality` value.
