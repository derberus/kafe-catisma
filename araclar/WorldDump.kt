package com.kafecatisma.app

/** Bulut derlemesinde haritayı metin olarak döker (önizleme için). */
fun main() {
    val t0 = System.nanoTime()
    val w = World()
    val ms = (System.nanoTime() - t0) / 1e6
    val sb = StringBuilder()
    sb.append("T $ms N ${w.nodes.size} S ${w.solids.size} B ${w.boxes.size}\n")
    for (b in w.boxes) sb.append(String.format(java.util.Locale.US, "%.2f %.2f %.2f %.2f %.2f %.2f %d %.0f %d\n", b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.color, b.mat, if (b.solid) 1 else 0))
    for (b in w.solids) sb.append(String.format(java.util.Locale.US, "SOLID %.2f %.2f %.2f %.2f %.2f %.2f\n", b.x0, b.y0, b.z0, b.x1, b.y1, b.z1))
    for (sp in w.allySpawns) sb.append("SPAWN ${sp[0]} ${sp[1]} ${w.blocked(sp[0], sp[1], 0.3f, 0f, 1.7f)}\n")
    for (set in w.enemySpawns) for (sp in set) sb.append("SPAWN ${sp[0]} ${sp[1]} ${w.blocked(sp[0], sp[1], 0.3f, 0f, 1.7f)}\n")
    for (pr in w.props) sb.append("PROP ${pr.model} ${pr.x} ${pr.z} ${pr.yaw}\n")
    sb.append("NODES\n")
    for (k in w.nodes.indices) sb.append(String.format(java.util.Locale.US, "%.2f %.2f %s\n", w.nodes[k][0], w.nodes[k][1], w.links[k].joinToString(",")))
    print(sb)
}
