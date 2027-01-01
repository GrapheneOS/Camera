package app.grapheneos.camera

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidxc.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Night mode photos put GCamera:HdrPlusMakernote in extended XMP APP1 segments. Clearing EXIF
 * removed the main XMP segment but left the extended segments behind.
 */
@RunWith(AndroidJUnit4::class)
class ExtendedXmpRegressionTest {

    @Test
    fun clearingExif_removesExtendedXmpSegments() {
        val jpeg = jpegWithXmp()
        val exif = ExifInterface(ByteArrayInputStream(jpeg))
        exif.clearExif()

        val saved = ByteArrayOutputStream()
        exif.saveAttributes(ByteArrayInputStream(jpeg), saved)
        val bytes = saved.toByteArray()

        assertFalse(
            "extended XMP identifier should be removed",
            bytes.containsBytes(EXTENDED_XMP_IDENTIFIER),
        )
        assertFalse(
            "night mode XMP data should be removed",
            bytes.containsBytes("HdrPlusMakernote".toByteArray()),
        )
        assertFalse(
            "main XMP identifier should be removed",
            bytes.containsBytes(STANDARD_XMP_IDENTIFIER),
        )
    }

    @Test
    fun savingOtherAttributes_preservesExtendedXmpSegments() {
        val jpeg = jpegWithXmp()
        val exif = ExifInterface(ByteArrayInputStream(jpeg))
        exif.setAttribute(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_ROTATE_90.toString(),
        )

        val saved = ByteArrayOutputStream()
        exif.saveAttributes(ByteArrayInputStream(jpeg), saved)
        val bytes = saved.toByteArray()

        assertTrue(
            "extended XMP segment should be preserved when XMP is not removed",
            bytes.containsBytes(EXTENDED_XMP_IDENTIFIER),
        )
        assertTrue(
            "extended XMP data should be preserved when XMP is not removed",
            bytes.containsBytes("HdrPlusMakernote".toByteArray()),
        )
    }

    private fun jpegWithXmp(): ByteArray {
        val jpeg = noiseJpeg()
        val out = ByteArrayOutputStream()
        out.write(jpeg, 0, 2) // SOI
        out.write(app1Segment(STANDARD_XMP_IDENTIFIER, XMP_PACKET))
        val extended = ByteArrayOutputStream().apply {
            write(EXTENDED_XMP_GUID)
            writeInt(EXTENDED_XMP_DATA.size)
            writeInt(0)
            write(EXTENDED_XMP_DATA)
        }.toByteArray()
        out.write(app1Segment(EXTENDED_XMP_IDENTIFIER, extended))
        out.write(jpeg, 2, jpeg.size - 2)
        return out.toByteArray()
    }

    private fun app1Segment(identifier: ByteArray, data: ByteArray): ByteArray {
        val length = 2 + identifier.size + data.size
        return ByteArrayOutputStream().apply {
            write(0xff)
            write(0xe1)
            write((length shr 8) and 0xff)
            write(length and 0xff)
            write(identifier)
            write(data)
        }.toByteArray()
    }

    private fun ByteArrayOutputStream.writeInt(value: Int) {
        write((value shr 24) and 0xff)
        write((value shr 16) and 0xff)
        write((value shr 8) and 0xff)
        write(value and 0xff)
    }

    private fun ByteArray.containsBytes(needle: ByteArray): Boolean {
        for (i in 0..size - needle.size) {
            if (needle.indices.all { this[i + it] == needle[it] }) return true
        }
        return false
    }

    companion object {
        private val STANDARD_XMP_IDENTIFIER =
            "http://ns.adobe.com/xap/1.0/\u0000".toByteArray()
        private val EXTENDED_XMP_IDENTIFIER =
            "http://ns.adobe.com/xmp/extension/\u0000".toByteArray()
        private val XMP_PACKET =
            "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"/>".toByteArray()
        private val EXTENDED_XMP_GUID =
            "0123456789ABCDEF0123456789ABCDEF".toByteArray()
        private val EXTENDED_XMP_DATA =
            "<x:xmpmeta><rdf:Description GCamera:HdrPlusMakernote=\"secret\"/></x:xmpmeta>"
                .toByteArray()
    }
}
