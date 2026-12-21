package com.kafecatisma.app

/** Bulut derlemesinde haritayı metin olarak döker (önizleme için). */
fun main() {
    val t0 = System.nanoTime()
    val w = World()
    val ms = (System.nanoTime() - t0) / 1e6
    val sb = StringBuilder()
    sb.append("T $ms N ${w.nodes.size} S ${w.solids.size} B ${w.boxes.size}\n")
    for (b in w.boxes) sb.append(String.format(java.util.Locale.US, "%.2f %.2f %.2f %.2f %.2f %.2f %d %.0f %d\n", b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.color, b.mat, if (b.solid) 1 else 0))
    sb.append("NODES\n")
    for (k in w.nodes.indices) sb.append(String.format(java.util.Locale.US, "%.2f %.2f %s\n", w.nodes[k][0], w.nodes[k][1], w.links[k].joinToString(",")))
    print(sb)
}
