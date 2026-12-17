# External and Secure Launch

## Retaking and confirming a photo from another app

### Preconditions

- A third-party app is installed from which Camera can be launched to take a photo and view the resulting image.

### Steps

1. Launch Camera from the test app.
2. Take a photo.
3. On the confirmation screen, press a volume button. Verify that the previous photo is still displayed and no new photo is taken.
4. Tap `Retake` and take a photo of a different scene.
5. Tap `Confirm`.
6. Open the result in the test app.

### Expected Result

- Pressing a volume button on the confirmation screen does not take a new photo.
- `Retake` returns to the camera.
- The test app receives the photo taken after `Retake`, not the first photo.

---

## Recording and confirming a video from a third-party app

### Preconditions

- A third-party app is installed that can launch Camera to record a video and play the resulting file.

### Steps

1. Launch Camera from the test app to record a video.
2. Attempt to switch modes using a gesture.
3. Record a video, stop recording, and tap `Play Preview` on the confirmation screen.
4. Play the video and use the system Back action to return to the confirmation screen.
5. Tap `Confirm`. Play the received video in the third-party app.

### Expected Result

- Switching modes is unavailable.
- The preview plays the recorded video.
- The third-party app receives the confirmed file.

---

## Accessing photos in Gallery from the lock screen

### Preconditions

- The camera shortcut on the lock screen opens Camera.
- There is a photo in the regular Gallery.

### Steps

1. Lock the device and open Secure Camera using the system shortcut.
2. Tap Gallery before taking any new photos. Verify that the photo from the regular Gallery is not displayed. If Gallery opens, exit it.
3. Take two different photos.
4. Open Gallery and check which photos are available.
5. Open the latest photo, tap the trash icon, and confirm deletion using `Delete`.
6. Exit Gallery and open the remaining photo using the thumbnail.

### Expected Result

- The photo from the regular Gallery is inaccessible before taking any new photos.
- Only photos taken during the current Secure Camera session are visible.
- After deleting the latest photo, the thumbnail shows the previous photo from the current session.

---

## Restricting Share and Edit in Secure Camera

### Preconditions

- The camera shortcut on the lock screen opens Camera.

### Steps

1. Lock the device and open Camera from the lock screen. Take a photo and open it using the thumbnail.
2. Check `Share`, `Edit`, and `Edit with` individually. If an action is displayed, tap it. If a message or prompt appears, dismiss it without unlocking the device. If an action is not displayed, record that it is unavailable.
3. Close the secure viewer.
4. Unlock the device and open the regular Camera app.
5. Open the same file in the regular Gallery. Verify that `Share` opens the system share sheet, then close it without sharing the file.

### Expected Result

- During the secure session, the file is not shared with an external recipient and the editor does not open.
- After unlocking the device, regular sharing is available if a compatible receiving app is installed.

---

## Secure Camera settings do not affect the regular session

### Preconditions

- The camera shortcut on the lock screen opens Camera.

### Steps

1. In the regular Camera app, note the current `Timer` and `Image Quality` values. Lock the device and open Camera from the lock screen.
2. In `CAMERA`, select a `Timer` value different from the original. Open `More Settings` and save a different valid `Image Quality` value.
3. On the `More Settings` screen, check whether a folder can be selected using `Storage Location`.
4. Turn off the screen to close the secure session.
5. Unlock the device, open the regular Camera app, and compare both settings with their original values.

### Expected Result

- The storage folder cannot be changed in Secure Camera.
- The regular Camera app retains the original `Timer` and `Image Quality` values.
