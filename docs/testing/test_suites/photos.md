# Photos

## Taking photos with the front and rear cameras

### Steps

1. Select `CAMERA`. Switch to the rear camera if the front camera is active. Take a photo.
2. Open the photo using the thumbnail.
3. Return to the camera and switch to the front camera.
4. Take a photo with the front camera and open it using the thumbnail.
5. Exit Gallery, switch to the rear camera, and take another photo of a different object.
6. Open the latest photo. Swipe to the two previous photos and verify that each shows the intended object or viewpoint.

### Expected Result

- After each photo is taken, the thumbnail shows the latest photo.
- Each photo shows the scene captured by the corresponding camera.
- The previous photos are retained as separate files.

---

## Enabling and disabling location tagging

### Preconditions

- An EXIF metadata viewer is installed that can display GPS coordinates, the date and time a photo was taken, and other photo metadata.

### Steps

1. Open `CAMERA` and the quick settings panel.
2. Enable `Geo-tagging`. If Camera requests location permission, grant it.
3. Check the state of the icon.
4. Disable `Geo-tagging`.
5. Check the state of the icon.
6. Close the panel and take a photo.
7. Open the new JPEG file in the EXIF viewer. Verify that it contains no GPS tags.

### Expected Result

- The icon reflects the selected setting state.
- After disabling `Geo-tagging`, the photo is saved without GPS coordinates added by Camera.

---

## Taking a photo when location is unavailable

### Preconditions

- `Geo-tagging` is enabled.
- Camera cannot obtain location coordinates even though location permission has been granted.
- An EXIF metadata viewer is installed that can display GPS coordinates, the date and time a photo was taken, and other photo metadata.

### Steps

1. Open `CAMERA`.
2. Take a photo.
3. Check the warning message.
4. Open the resulting photo using the thumbnail.
5. Open the JPEG file in the EXIF viewer and check whether it contains GPS tags.

### Expected Result

- `Couldn't attach location to image/video since it's currently unavailable` is displayed.
- The photo is saved and opens successfully.
- The new file contains no GPS coordinates added by Camera.

---

## Taking photos in NIGHT mode

### Preconditions

- `NIGHT` is available for the selected camera.

### Steps

1. Open `CAMERA`.
2. Switch to `NIGHT`.
3. Point the camera at a stationary object.
4. Take a photo and wait for the thumbnail to appear.
5. Open the photo using the thumbnail.
6. Return to `CAMERA`, take a regular photo, and open it.

### Expected Result

- The viewfinder and photo capture button are displayed when switching to `NIGHT`.
- Tapping the thumbnail opens the saved photo.
- After returning to `CAMERA`, a regular photo is saved and opens successfully.

---

## Independence of EXIF removal and Geo-tagging

### Preconditions

- Camera can obtain location coordinates.
- An EXIF metadata viewer is installed that can display GPS coordinates, the date and time a photo was taken, and other photo metadata.

### Steps

1. Enable `Geo-tagging` in `CAMERA` quick settings. Open `More Settings`, enable `Remove EXIF data after capture`, and return to the camera.
2. Take a photo and check its metadata.
3. Return to Camera and disable `Geo-tagging` in quick settings. Leave the EXIF removal setting unchanged.
4. Take a second photo and compare the metadata.
5. Return to Camera, enable `Geo-tagging` again, and disable `Remove EXIF data after capture` in `More Settings`. Take a third photo and check its GPS tags.

### Expected Result

- The first and third photos contain GPS data added by Camera when location is available.
- The second photo contains no coordinates added by Camera.
- All photos have the correct orientation. EXIF removal does not disable location tagging.

---

## EXIF metadata in time zones with negative UTC offsets

### Preconditions

- An EXIF metadata viewer is installed that can display GPS coordinates, the date and time a photo was taken, and other photo metadata.

### Steps

1. In `More Settings`, disable `Remove EXIF data after capture`. Note the original time zone. In Android settings, select a time zone with a negative UTC offset that includes non-zero minutes. Record the offset applicable on the test date.
2. Record the local date and time shown by the Android clock, then take a photo.
3. Compare `DateTimeOriginal` and `OffsetTimeOriginal` in the first file with the recorded values.
4. Select a time zone with a negative UTC offset consisting of whole hours. Record the offset and local date and time, then take another photo.
5. Compare the metadata of the second photo with the recorded values. Verify that the metadata of the first photo has not changed. Restore the original time zone.

### Expected Result

- The local date and time in both photos correspond to when each photo was taken.
- `OffsetTimeOriginal` correctly stores the negative sign, hours, and minutes for both offsets.
- The metadata of the first file remains unchanged.
