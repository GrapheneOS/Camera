# Gallery and Media

## Opening Gallery when no photos or videos exist

### Preconditions

- There are no photos or videos in Gallery.

### Steps

1. Open `CAMERA`.
2. Check the round button to the right of the photo capture button.
3. Tap that button.
4. Take a photo.
5. Check the thumbnail and open the photo.

### Expected Result

- The Gallery button has no thumbnail while there are no saved files.
- Attempting to open Gallery displays `Captured photos/videos not found`.
- After taking a photo, its thumbnail appears on the Gallery button.
- Tapping the thumbnail opens the new photo.

---

## Viewing a photo and returning to the viewfinder

### Steps

1. Take a photo and open it using the thumbnail.
2. Verify that the newly taken photo opens.
3. Wait for Gallery to load. If the toolbar is hidden, tap the photo once and check the actions in the top toolbar.
4. Tap the Back arrow.

### Expected Result

- The correct photo opens with no distortion of its aspect ratio.
- In the regular viewer, the edit, delete, information, and Share icons and the additional menu are available.
- The viewfinder displays the camera image again after returning.

---

## Checking File Details for the current photo

### Preconditions

- There are two different photos in Gallery.

### Steps

1. Open the latest photo using the thumbnail.
2. Tap the information icon in the top toolbar.
3. Check the name, path, size, resolution, creation date, and last modified date.
4. Record the values and tap `OK`. Verify that the same photo remains open.
5. Find the file in Files or a metadata viewer and compare the available values.
6. Return to Camera, open the second photo, and check its details.

### Expected Result

- `File Details` opens with the following fields: `File Name`, `File Path`, `File Size`, `Resolution`, `File Created On`, and `Last Modified On`.
- The available name, path, and other details belong to the open file. Dates match the available file or storage metadata. If the creation date is unavailable in that metadata, Camera may display a date derived from the file name without a time zone. If neither source is available, `Not Found` is displayed.
- Tapping `OK` closes the dialog and returns to the same photo.
- After switching to a different photo, the displayed details belong to that photo, not the previous file.

---

## Canceling photo deletion

### Steps

1. Take a photo and open it using the thumbnail. Note its contents and record its file name from `File Details`. Close the details using `OK`.
2. Tap the trash icon in the top toolbar.
3. Check the dialog text and file name.
4. Tap `Cancel`.
5. Verify that the same photo remains open. Return to the camera and reopen it using the thumbnail.

### Expected Result

- The `Are you sure?` dialog asks whether to delete the current file and displays `Cancel` and `Delete` buttons.
- The dialog displays the selected file's name.
- After canceling, the photo remains accessible with its contents unchanged.

---

## Confirming deletion of a selected photo

### Preconditions

- There are several different photos in Gallery that can be deleted.

### Steps

1. Open one of these photos.
2. Open `File Details` and note the file name.
3. Close the details and tap the trash icon.
4. Verify that the dialog displays that file's name.
5. Tap `Delete`.
6. Verify in Gallery and Files that the selected file is gone, while the adjacent photos still open and remain unchanged.
7. Return to `CAMERA` and check the thumbnail.

### Expected Result

- After confirming deletion, the selected photo is no longer available in Gallery.
- The other photos remain accessible and unchanged.
- The thumbnail does not show the deleted file as the latest available photo.

---

## Opening Share and canceling photo sharing

### Steps

1. Take a photo and open it using the thumbnail.
2. Tap the `Share` icon in the top toolbar.
3. If Android displays a thumbnail in the share sheet, compare it with the open photo.
4. Close the share sheet without selecting a recipient.
5. Open Share again.

### Expected Result

- The system share sheet opens for the selected image.
- If a thumbnail is displayed in the share sheet, it matches the selected photo.
- After canceling, the same photo remains open and its contents are unchanged.
- Share can be opened again.

---

## Additional menu with Edit with

### Steps

1. Open a photo in Gallery and open the additional menu in the top toolbar.
2. Verify that `Edit with` is available.
3. Close the menu without selecting an action.
4. Open the menu again and verify that `Edit with` is still available.

### Expected Result

- `Edit with` is available in the additional menu.
- The same photo remains displayed after closing the menu.
- The menu can be opened again.

---

## Deleting the latest photo and updating the thumbnail

### Preconditions

- There are at least two different photos in Gallery.

### Steps

1. Open the latest photo using the thumbnail.
2. Tap the trash icon and confirm deletion using `Delete`.
3. Return to the camera.
4. Tap the thumbnail and check which photo opens. Exit Gallery.
5. Close and reopen Camera. Tap the thumbnail and repeat the check.

### Expected Result

- The latest photo is deleted from Gallery and storage.
- The thumbnail shows the previous photo, and that photo opens successfully.
- After relaunching Camera, the thumbnail still opens the previous photo.

---

## Deleting the only photo

### Preconditions

- Gallery contains exactly one photo that can be deleted and no videos.

### Steps

1. Open the photo using the thumbnail.
2. Tap Delete and confirm deletion.
3. Check Gallery and the viewfinder.
4. Take a new photo and open it.

### Expected Result

- The last file is deleted, and Gallery closes.
- The thumbnail does not point to the deleted file.
- The new photo is saved and opens successfully.

---

## Changing the storage folder and returning to DCIM

### Preconditions

- A separate test folder is available.

### Steps

1. In `More Settings`, check the path in `Storage Location`. If a different folder is selected, restore `DCIM/Camera`. Take a photo.
2. Open quick settings, then `More Settings`, then `Storage Location`. Select the test folder in the system dialog and confirm access. Return to the camera.
3. Take a photo and record a video. Check both file paths.
4. Return to `More Settings`. Tap the button next to `Storage Location` to restore DCIM and select No.
5. Verify that `Storage Location` still shows the previous folder. Tap the same button and select Yes.
6. Return to the camera, take a photo, and check its path in `File Details`.

### Expected Result

- The test folder remains selected after canceling.
- After confirmation, new files are saved to DCIM/Camera.
- Previously saved files in both folders are not deleted.

---

## Rapidly tapping Play twice

### Preconditions

- There is a video in Gallery.

### Steps

1. Open the video in Gallery.
2. Tap `Play` twice in quick succession.
3. Wait for playback to start.
4. Use Back once.
5. Tap `Play` again.

### Expected Result

- Only one Video Player opens.
- A single Back action returns to Gallery.
- The player can be opened again.

---

## Zooming after swiping between photos

### Preconditions

- There are two different photos in Gallery.

### Steps

1. Open the first photo and double-tap it.
2. Restore the original zoom level of the first photo and swipe to the second photo.
3. Return to the first photo and double-tap it.
4. Spread two fingers apart on the photo, then pinch them together.

### Expected Result

- Gestures affect the current photo, not the previously opened photo.
- After returning to the photo, zooming in and out works.

---

## Checking File Details for a video

### Preconditions

- There are two videos of different durations in Gallery.

### Steps

1. Open the first video in Gallery and open `File Details`.
2. Record the details and close the dialog using `OK`. Compare the available values with the file in storage.
3. Return to Gallery and swipe to the second video.
4. Open `File Details` again.

### Expected Result

- The displayed details belong to the selected video.
- Details from the previous file are not retained after switching videos.
- If file details are unavailable, Camera does not display values from another video instead.

---

## Retaining files after changing storage folders

### Preconditions

- Two accessible test folders are available.

### Steps

1. Open quick settings, then `More Settings`, then `Storage Location`. Select the first folder and grant access. Return to the camera and take a photo.
2. Select the second folder in the same way and take a photo of a different scene.
3. Select the first folder again and take another photo that differs from the previous ones.
4. Open the new photos in Gallery and check each file's path in `File Details`.

### Expected Result

- All three photos open successfully while access to the folders is available.
- The first and third photos are stored in the first folder, and the second photo is stored in the second folder.
- Selecting a folder again does not create copies of previously saved files.
