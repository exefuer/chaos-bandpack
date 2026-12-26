package com.chaos.bandpack.data.pack
import com.chaos.bandpack.data.icon.IconSpec
import com.chaos.bandpack.data.icon.IconConvert
import com.chaos.bandpack.data.icon.LvglIconCodec
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class N67PackTest {
    private val repo = File(System.getProperty("chaos.repo"))
    private fun assets(): PackAssets {
        val template = File(repo, "n67/importer.lua.in").readText(Charsets.UTF_8)
        return PackAssets(File(repo,"n67/generated/resource.bin").readBytes(), File(repo,"n67/assets/icon.bin").readBytes(),template,template)
    }
    private fun golden(count: Int) = javaClass.getResourceAsStream("/n67/golden-$count.bin")!!.use { it.readBytes() }
    @Test fun independentPythonGolden() {
        for (n in listOf(1,4,30,126)) {
            val bytes=golden(n);val parsed=ShellBuilder.parse(bytes)
            assertEquals(n,parsed.files.size)
            val back=ShellBuilder.build(parsed.files.map { ShellBuilder.Entry(it.first,it.second) },parsed.pkg,parsed.displayName,parsed.preview)
            assertArrayEquals("Python reference count=$n",bytes,back)
            assertEquals(0x158,ShellWriter.readU32(bytes,0xDC))
            assertEquals(0x158+n*16+16,ShellWriter.readU32(bytes,0x20))
        }
    }
    @Test fun rejectTruncationAndWrongLeafLengths() {
        val raw=golden(4)
        assertTrue(runCatching { ShellBuilder.parse(raw.copyOf(raw.size-1)) }.isFailure)
        val bad=raw.copyOf();val leaf=ShellWriter.readU32(raw,0x158+8);bad[leaf+2]=1
        assertTrue(runCatching { ShellBuilder.parse(bad) }.isFailure)
        assertTrue(runCatching { ShellBuilder.build(listOf(ShellBuilder.Entry("_lua/_Lua/a.dat",ByteArray(65536))),"434999999991","test",ShellBuilder.previewOf(raw)) }.isFailure)
    }
    @Test fun nativeMappingAndPixelOrder() {
        val manifest=Json.parseToJsonElement(File(repo,"n67/icon-mapping.json").readText(Charsets.UTF_8)).jsonArray
        assertEquals(manifest.map { it.jsonObject.getValue("stem").jsonPrimitive.content },IconSpec.DESKTOP.map { it.stem })
        assertEquals(manifest.map { it.jsonObject.getValue("name").jsonPrimitive.content },IconSpec.DESKTOP.map { it.label })
        assertEquals(83,IconSpec.SLOTS.size)
        val system = Json.parseToJsonElement(File(repo,"n67/system-icon-mapping.json").readText(Charsets.UTF_8)).jsonArray
        for (x in system) {
            val slot = IconSpec.stemOf(x.jsonObject.getValue("stem").jsonPrimitive.content)!!
            assertEquals(x.jsonObject.getValue("width").jsonPrimitive.int,slot.width)
            assertEquals(x.jsonObject.getValue("height").jsonPrimitive.int,slot.height)
        }
        assertEquals("interconnect",IconSpec.matchName("融合设备")!!.stem)
        assertEquals("vitality_scale",IconSpec.matchName("元气值")!!.stem)
        assertNull(IconSpec.matchName("更多"));assertNull(IconSpec.matchName("sports_status"))
        val pixels=IntArray(10000) { 0xD0112233.toInt() }
        pixels[0]=0;pixels[9999]=0x8033AA66.toInt()
        val encoded=LvglIconCodec.bgra(pixels,100,100)
        assertEquals(40004,encoded.size)
        assertEquals(5 or (100 shl 10) or (100 shl 21),ShellWriter.readU32(encoded,0))
        assertEquals(0x33,encoded[8].toInt() and 255);assertEquals(0x22,encoded[9].toInt() and 255)
        assertEquals(0x11,encoded[10].toInt() and 255);assertEquals(0xD0,encoded[11].toInt() and 255)
        assertArrayEquals(pixels,LvglIconCodec.decode(encoded).pixels)
        assertTrue(runCatching { LvglIconCodec.decode(encoded.copyOf(encoded.size-1)) }.isFailure)
        val scaled=IconConvert.convert(IntArray(32*32) { 0xFF112233.toInt() },32,32).first
        assertEquals(40004,scaled.size);assertTrue(LvglIconCodec.decode(scaled).pixels.all { it==0xFF112233.toInt() })
        assertTrue(runCatching { IconConvert.convert(IntArray(4096),64,64) }.exceptionOrNull() is IconConvert.Blank)
    }
    @Test fun customCoverPixelsEncode() {
        val w = PreviewFactory.W; val h = PreviewFactory.H
        val px = IntArray(w * h) { i ->
            val x = i % w; val y = i / w
            if (x < 40 && y < 40) 0
            else (0xFF shl 24) or ((0x20 + x % 200) shl 16) or ((0x40 + y % 180) shl 8) or 0x80
        }
        val blob = PreviewFactory.buildBlobFromPixels(px)
        ShellBuilder.checkPreview(blob)
        val (dw, dh, raw) = PreviewFactory.decodeBlock(blob)
        assertEquals(w, dw); assertEquals(h, dh)
        val idx = raw.copyOfRange(1024, raw.size)
        assertEquals(0, idx[0].toInt())
        assertNotEquals(0, idx[(h / 2) * w + w / 2].toInt())
        assertTrue(runCatching { PreviewFactory.buildBlobFromPixels(IntArray(10)) }.isFailure)
        val full = PreviewFactory.buildBlobFromPixels(IntArray(w * h) { 0xFF336699.toInt() })
        val (_, _, fullRaw) = PreviewFactory.decodeBlock(full)
        assertEquals(w * h + 1024, fullRaw.size)
        assertNotEquals(0, fullRaw[1024].toInt())
        val font = ByteArray(1024) { (it and 255).toByte() }; byteArrayOf(0, 1, 0, 0).copyInto(font)
        val built = FontPackBuilder.build(assets(), FontPackBuilder.Inputs("封面","N67 cover","封面测试",null,font), blob)
        assertArrayEquals(blob, ShellBuilder.parse(built.bytes).preview)
    }

    @Test fun fontChunkTransportAndEscapedLabel() {
        val font=ByteArray(130001) { (it and 255).toByte() };byteArrayOf(0,1,0,0).copyInto(font)
        val out=FontPackBuilder.build(assets(),FontPackBuilder.Inputs("测试字体","N67 font","字体 \"测试\"",null,font),ShellBuilder.previewOf(golden(1)))
        val parsed=ShellBuilder.parse(out.bytes)
        assertEquals(listOf(64000,64000,2001),parsed.files.drop(1).map { it.second.size })
        assertArrayEquals(font,parsed.files.drop(1).fold(ByteArray(0)) { a,b -> a+b.second })
        val lua=String(parsed.files[0].second,Charsets.UTF_8)
        assertTrue(lua.contains("测试字体"));assertFalse(lua.contains("__N67_MANIFEST__"));assertFalse(lua.contains("/dev/chaos"))
        assertTrue(runCatching { FontPackBuilder.build(assets(),FontPackBuilder.Inputs("bad name","a","a",null,font),parsed.preview) }.isFailure)
        val dump=File("build/n67-check").apply { mkdirs() };File(dump,"font-pack.bin").writeBytes(out.bytes)
        File(dump,"font-main.lua").writeBytes(parsed.files[0].second)
        parsed.files.drop(1).forEach { File(dump,it.first.substringAfterLast('/')).writeBytes(it.second) }
    }
    @Test fun allIconsAndOmittedSlots() {
        val bin=LvglIconCodec.bgra(IntArray(10000) { 0xFF23AEDD.toInt() },100,100)
        val icons=IconSpec.export(IconSpec.SLOTS.associate { it.stem to LvglIconCodec.bgra(IntArray(it.width*it.height) { 0xFF23AEDD.toInt() },it.width,it.height) })
        val out=IconPackBuilder.build(assets(),IconPackBuilder.Inputs("图标包","N67 icons","图标导入",null,icons),ShellBuilder.previewOf(golden(1)))
        val parsed=ShellBuilder.parse(out.bytes);assertEquals(84,parsed.files.size)
        assertEquals(icons.map { it.stem+".dat" },parsed.files.drop(1).map { it.first.substringAfterLast('/') })
        assertTrue(parsed.files.drop(1).all { LvglIconCodec.decode(it.second).pixels.all { p -> p==0xFF23AEDD.toInt() } })
        val partial=IconPackBuilder.build(assets(),IconPackBuilder.Inputs("one","one","one",null,listOf(icons.first())),parsed.preview)
        assertEquals(2,ShellBuilder.parse(partial.bytes).files.size)
        assertTrue(runCatching { IconPackBuilder.build(assets(),IconPackBuilder.Inputs("bad","bad","bad",null,listOf(Cipk.Icon("share",bin))),parsed.preview) }.isFailure)
        val dump=File("build/n67-check").apply { mkdirs() };File(dump,"icons-pack.bin").writeBytes(out.bytes)
        File(dump,"icons-main.lua").writeBytes(parsed.files[0].second)
        parsed.files.drop(1).forEach { File(dump,it.first.substringAfterLast('/')).writeBytes(it.second) }
    }
}
