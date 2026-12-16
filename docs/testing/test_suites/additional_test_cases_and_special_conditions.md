# Additional Test Cases and Special Conditions

## Canceling video recording before the recording timer appears

### Preconditions

- After tapping the recording button, there is a delay long enough to tap it again before the recording timer appears.

### Steps

1. In `VIDEO`, tap the recording button.
2. Tap the same button again before the recording timer appears.
3. Wait for the initial delay to elapse. Verify that the recording timer has not appeared and there is no new video in Gallery. Return to the camera.
4. Start a new recording, stop it, and open the result.

### Expected Result

- The first recording attempt is canceled. Recording does not start automatically after preparation finishes.
- The new recording is saved and plays successfully.

---

## Handling a write failure when capturing a photo to a protected test file

### Preconditions

- A test file with known contents is available.
- A test app is installed that can launch Camera to take a photo and pass the file without granting write permission.

### Steps

1. Launch Camera from the test app to take a photo (`IMAGE_CAPTURE`) and pass the prepared file without granting write permission.
2. Take a photo and confirm it.
3. Check the result in the test app.
4. Compare the contents of the test file with its original contents.

### Expected Result

- The test app receives a cancellation or write error instead of a success result.
- The original test file remains unchanged.
