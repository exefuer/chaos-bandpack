package com.chaos.bandpack.data.pack
import com.chaos.bandpack.data.icon.IconSpec
import com.chaos.bandpack.data.icon.LvglIconCodec

/** Phone-created N67 importer faces. Native Chaos is installed separately. */
object FontPackBuilder {
    const val LABEL_BYTES = 12
    const val CHUNK_BYTES = 64000
    const val MAX_FONT_BYTES = 8_000_000
    class Inputs(val label: String, val packName: String, val title: String, val pkgName: String?, val font: ByteArray)
    class Result(val bytes: ByteArray, val pkgName: String, val packName: String)
    fun build(a: PackAssets, inputs: Inputs, preview: ByteArray): Result {
        checkLabel(inputs.label)
        require(inputs.font.size in 12..MAX_FONT_BYTES) { "字体需在 12 字节至 8 MB 之间，请精简字集" }
        require(inputs.font.take(4) == listOf<Byte>(0, 1, 0, 0)) { "需要独立 TrueType 字体" }
        val pkg = inputs.pkgName ?: ShellWriter.pkgFor(inputs.font + inputs.label.toByteArray(Charsets.UTF_8))
        val chunks = (inputs.font.indices step CHUNK_BYTES).map { inputs.font.copyOfRange(it, minOf(it + CHUNK_BYTES, inputs.font.size)) }
        val leaves = chunks.mapIndexed { i, bytes -> ShellBuilder.Entry("_lua/_Lua/font-%03d.dat".format(i), bytes) }
        val manifest = manifest("font", pkg, inputs.label, inputs.title, leaves, emptyList())
        val entries = listOf(ShellBuilder.Entry("_lua/_Lua/main.lua", importer(a.fontLua, manifest))) + leaves
        val out = ShellBuilder.build(entries, pkg, inputs.packName, preview)
        verifyBuilt(out, pkg, inputs.packName, entries)
        return Result(out, pkg, inputs.packName)
    }
}
object IconPackBuilder {
    const val SHORT_BYTES = 12
    class Inputs(val short: String, val packName: String, val title: String, val pkgName: String?, val icons: List<Cipk.Icon>)
    class Result(val bytes: ByteArray, val pkgName: String, val packName: String, val iconCount: Int)
    fun build(a: PackAssets, inputs: Inputs, preview: ByteArray): Result {
        checkLabel(inputs.short)
        require(inputs.icons.size in 1..IconSpec.SLOTS.size)
        require(inputs.icons.map { it.stem }.toSet().size == inputs.icons.size) { "图标重复" }
        for (ic in inputs.icons) {
            require(IconSpec.stemOf(ic.stem) != null) { "9 Pro 没有这个图标槽位：${ic.stem}" }
            val image = LvglIconCodec.decode(ic.data)
            val slot = requireNotNull(IconSpec.stemOf(ic.stem))
            require(image.width == slot.width && image.height == slot.height && ic.data.size == 4 + slot.width * slot.height * 4)
        }
        val icons = inputs.icons.sortedBy { it.stem }
        val pkg = inputs.pkgName ?: ShellWriter.pkgFor(Cipk.build(icons) + inputs.short.toByteArray(Charsets.UTF_8))
        val leaves = icons.map { ShellBuilder.Entry("_lua/_Lua/${it.stem}.dat", it.data) }
        val manifest = manifest("icons", pkg, inputs.short, inputs.title, leaves, icons.map { it.stem })
        val entries = listOf(ShellBuilder.Entry("_lua/_Lua/main.lua", importer(a.iconLua, manifest))) + leaves
        val out = ShellBuilder.build(entries, pkg, inputs.packName, preview)
        verifyBuilt(out, pkg, inputs.packName, entries)
        return Result(out, pkg, inputs.packName, icons.size)
    }
}
private fun checkLabel(label: String) {
    require(label.toByteArray(Charsets.UTF_8).size in 1..12 && label.none { it.isWhitespace() || it.code < 32 }) {
        "素材短名须为 1..12 个 UTF-8 字节，不能含空格或控制字符"
    }
}
private fun quoted(s: String) = "\"${luaQuote(s)}\""
private fun manifest(kind: String, pkg: String, label: String, title: String,
                     leaves: List<ShellBuilder.Entry>, stems: List<String>): String {
    ShellWriter.checkPkg(pkg); ShellWriter.checkPkgAgainst(pkg)
    val entries = leaves.mapIndexed { i, e ->
        val sum = e.data.sumOf { it.toInt() and 255 }
        "{src=${quoted(e.path.substringAfterLast('/'))},bytes=${e.data.size},sum=$sum" +
            (if (kind == "icons") ",stem=${quoted(stems[i])},width=${IconSpec.stemOf(stems[i])!!.width},height=${IconSpec.stemOf(stems[i])!!.height}" else "") + "}"
    }.joinToString(",\n")
    return "{kind=${quoted(kind)},pkg=${quoted(pkg)},label=${quoted(label)},title=${quoted(title)}," +
        "stems={${IconSpec.SLOTS.joinToString(",") { quoted(it.stem) }}},entries={$entries}}"
}
private fun importer(template: String, manifest: String): ByteArray {
    val token = "__N67_MANIFEST__"
    require(template.split(token).size == 2) { "N67 导入模板不匹配" }
    val text = template.replace("\r\n", "\n").replace(token, manifest)
    require(token !in text && "/dev/chaos" !in text && "chaos_sup.ko" !in text)
    return text.toByteArray(Charsets.UTF_8).also { require(it.size <= 65535) }
}
internal fun verifyBuilt(out: ByteArray, pkgName: String, packName: String, entries: List<ShellBuilder.Entry>) {
    val p = ShellBuilder.parse(out)
    require(p.pkg == pkgName && p.displayName == packName && p.files.size == entries.size)
    entries.forEachIndexed { i, e -> require(p.files[i].first == e.path && p.files[i].second.contentEquals(e.data)) }
}
internal fun patchLua(src: String, map: Map<String, String>): String {
    var out = src.replace("\r\n", "\n").replace('\r', '\n')
    for ((ph, value) in map) {
        require(out.split(ph).size == 2) { "模板占位符数量错误：$ph" }
        out = out.replace(ph, luaQuote(value))
    }
    return out
}
/** Three-digit escapes prevent a following digit from changing the escape. */
internal fun luaQuote(s: String): String = buildString {
    for (ch in s) when {
        ch == '"' || ch == '\\' -> { append('\\'); append(ch) }
        ch.code < 32 -> append("\\%03d".format(ch.code))
        else -> append(ch)
    }
}
