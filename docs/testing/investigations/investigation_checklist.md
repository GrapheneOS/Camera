# GrapheneOS Camera: Investigation

## Photo quality setting migration when updating Camera

### Areas to investigate

- Identify the previous Camera versions that used the `emphasis_on_quality` setting and its name in the user interface.
- Determine how the setting values are converted during an app update.
- Check whether the selected photo quality is retained after the update.
- Identify a compatible update path and define the manual test procedure.
- Determine whether two separate user profiles are required to test both states.

### Hypothesis to verify

- If the new quality preference key is absent, On is converted to 100 and Off to 95.
- After the update, photos can be taken and opened in both configurations.

---

## Recovering video recording after running out of storage space

### Areas to investigate

- Determine how to safely reduce the available storage space on a test device or emulator.
- Determine how much free storage space is required for Camera to start recording video.
- Check how Camera handles running out of storage space during recording.
- Identify the displayed messages and determine whether the portion of the video already recorded is saved.
- Check whether the saved file, if created, opens and plays successfully.
- Check whether a new video can be recorded and played after freeing up storage space.
- Determine how to reproduce both scenarios during manual testing without putting personal data at risk.

### Hypothesis to verify

- When storage space is insufficient, Camera either prevents recording from starting or stops an ongoing recording with an appropriate message.
- If a partial recording is saved, the file opens and plays successfully. An empty file does not count as a successful recording.
- Video recording becomes available again after freeing up storage space.

---

## Camera recovery after a system camera service failure

### Preconditions

- A test device or emulator is available on which the Android system camera service can be forcibly stopped and subsequently restored.

### Areas to investigate

- Determine how to forcibly stop the system camera service on a test device or emulator.
- Identify the permissions and tools required for the test.
- Check how Camera reacts when the service stops while the viewfinder is open.
- Determine whether the viewfinder recovers automatically after the service is restored or whether Camera must be reopened.
- Check whether a photo can be taken, saved, and opened in Gallery after recovery.
- Define a reproducible procedure for manual testing.

### Hypothesis to verify

- After the camera service is restored, the camera image is displayed in the viewfinder again.
- A new photo is saved and opens successfully in Gallery.
