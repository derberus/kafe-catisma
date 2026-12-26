package com.kafecatisma.app

import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Ağdan gelen bir ileti: gönderen (0 odayı kuran), türü ve içeriği. */
class Msg(val from: Int, val type: Int, data: ByteArray) { val d = DataInputStream(ByteArrayInputStream(data)) }

/** Aramada bulunan oda. */
class Room(val ip: String, val port: Int, val name: String, val code: String, val map: Int, val mode: Int, val size: Int, val count: Int, val playing: Boolean) {
    val seen = System.nanoTime()
}

/** Odadaki kişi ya da sahadaki yer. owner: 0 odayı kuran, 1.. katılanlar, -1 bot. */
class Seat(val name: String, val team: Int, val owner: Int)

/** Odanın görünen hâli; değişince yenisi yapılır, eskisi değişmez. */
class Lobby(val map: Int, val mode: Int, val size: Int, val diff: Int, val seats: List<Seat>) {
    val solo get() = Game.isSolo(mode)

    /** Maç neden başlayamıyor; boş: başlayabilir. */
    fun problem(): String {
        if (seats.size < 2) return "Arkadaşın katılınca başlayabilirsin"
        if (seats.size > size * 2) return "${seats.size} kişisiniz: kişi sayısını artır"
        if (!solo) for (t in 0..1) if (seats.count { it.team == t } > size) return "${t + 1}. takım kalabalık: birine dokunup takımını değiştir"
        return ""
    }

    /** Sahadaki yerler: önce odadakiler, kalan yerlere bot. */
    fun roster(): List<Seat> {
        val out = ArrayList(seats)
        val bots = BOTS.shuffled()
        var k = 0
        if (solo) while (out.size < size * 2) out.add(Seat(bots[k++], 0, -1))
        else for (t in 0..1) while (out.count { it.team == t } < size) out.add(Seat(bots[k++], t, -1))
        return out
    }

    fun write(o: DataOutputStream, list: List<Seat> = seats) {
        o.writeByte(map); o.writeByte(mode); o.writeByte(size); o.writeByte(diff); o.writeByte(list.size)
        for (s in list) { o.writeUTF(s.name); o.writeByte(s.team); o.writeByte(s.owner) }
    }

    companion object {
        private val BOTS = listOf("Kurt", "Çakal", "Duman", "Pençe", "Barut", "Poyraz", "Gölge", "Bozkır")
        fun read(d: DataInputStream): Lobby {
            val map = d.readUnsignedByte().coerceIn(0, World.COUNT - 1)
            val mode = d.readUnsignedByte().coerceIn(0, Game.MODES - 1)
            val size = d.readUnsignedByte().coerceIn(1, 4)
            val diff = d.readUnsignedByte().coerceIn(0, 2)
            val n = d.readUnsignedByte().coerceIn(0, Net.MAX)
            return Lobby(map, mode, size, diff, List(n) { Seat(Net.clean(d.readUTF()), d.readUnsignedByte() and 1, d.readByte().toInt()) })
        }
    }
}

/**
 * Aynı Wi-Fi'de oyun: oda kurma, oda arama ve ileti taşıma. Sunucu yoktur; odayı kuran telefon herkesin iletisini dağıtır.
 * Android'e bağlı değildir (bulut denemesinde bilgisayarda da çalışır). Oyunun kendisi iletileri Game içinde işler.
 */
class Net {
    companion object {
        const val VERSION = 3
        /** Oda aramasının bağlantı noktaları: ilki doluysa sıradaki kullanılır, arayan hepsine sorar. */
        private val UDP_PORTS = intArrayOf(21853, 47853, 25853)
        const val MAX = 8
        const val OFF = 0
        const val HOST = 1
        const val GUEST = 2

        // İleti türleri
        const val HELLO = 1
        const val WELCOME = 2
        const val DENY = 3
        const val LOBBY = 4
        const val START = 5
        const val LOADED = 6
        const val ROUND = 7
        const val SNAP = 8
        const val STATE = 9
        const val SHOT = 10
        const val NADE = 11
        const val HIT = 12
        const val HURT = 13
        const val SPAWN = 14
        const val END = 15
        const val BOMB = 16
        const val BOMB_REQ = 17
        const val BOOM = 18
        const val DROP_ADD = 19
        const val DROP_DEL = 20
        const val DROP_SET = 21
        const val TAKE = 22
        const val GIVE = 23
        const val DROP_REQ = 24
        const val MED = 26
        const val MED_DEL = 27
        const val PICKUP = 28
        const val HEALED = 29
        const val CARGO = 30
        const val CRATE_REQ = 31
        const val CRATE = 32
        const val READY = 33
        const val TO_LOBBY = 34
        const val TEAM = 36
        /** İçeriden: bağlantı koptu. */
        const val LOST = 100

        /** Ad: en çok 12 harf, yalnız harf, rakam, boşluk ve birkaç işaret. */
        fun clean(s: String): String {
            val t = s.filter { it.isLetterOrDigit() || it in " _-." }.trim().take(12).trim()
            return if (t.isEmpty()) "Oyuncu" else t
        }

        inline fun pack(type: Int, body: (DataOutputStream) -> Unit = {}): ByteArray {
            val b = ByteArrayOutputStream(64)
            val o = DataOutputStream(b)
            o.writeShort(0)
            o.writeByte(type)
            body(o)
            val a = b.toByteArray()
            val n = a.size - 2
            a[0] = (n shr 8).toByte()
            a[1] = n.toByte()
            return a
        }

        private const val ASK = "GNX?$VERSION"
        private const val ANSWER = "GNX!"

        /** Oda kodu: adresin son iki sayısı, 5 hane. Aynı ağda her telefonunki ayrıdır. */
        fun codeOf(ip: ByteArray) = "%05d".format(java.util.Locale.US, (ip[2].toInt() and 255) * 256 + (ip[3].toInt() and 255))

        /** Telefonun yerel ağ adresleri: önce Wi-Fi ve kendi bağlantı noktası. */
        fun addresses(): List<Pair<InetAddress, InetAddress?>> {
            val out = ArrayList<Triple<Int, InetAddress, InetAddress?>>()
            try {
                for (i in NetworkInterface.getNetworkInterfaces()) {
                    if (!i.isUp || i.isLoopback) continue
                    val n = i.name.lowercase()
                    for (a in i.interfaceAddresses) {
                        val ip = a.address
                        if (ip !is Inet4Address || !ip.isSiteLocalAddress) continue
                        out.add(Triple(if (n.startsWith("wlan") || n.startsWith("ap") || n.startsWith("swlan")) 0 else if (n.startsWith("rmnet") || n.startsWith("ccmni") || n.startsWith("tun")) 2 else 1, ip, a.broadcast))
                    }
                }
            } catch (e: Exception) {}
            return out.sortedBy { it.first }.map { it.second to it.third }
        }
    }

    @Volatile var role = OFF
        private set
    /** Odadaki sıram: 0 kuran. */
    @Volatile var myId = 0
        private set
    @Volatile var lobby: Lobby? = null
        private set
    @Volatile var code = ""
        private set
    /** Ekranda gösterilecek son sorun. */
    @Volatile var error = ""
    @Volatile var playing = false
        private set
    @Volatile var searching = false
        private set
    /** Koda ya da ada göre odaya girilmeye çalışılıyor. */
    @Volatile var joining = false
        private set
    @Volatile var name = "Oyuncu"
    val found = ConcurrentHashMap<String, Room>()
    /** Oyun döngüsünün okuyacağı iletiler. */
    val inbox = ConcurrentLinkedQueue<Msg>()
    /** Telefon yayın iletilerini ancak izin istenirse alır (MainActivity). */
    var onLock: (Boolean) -> Unit = {}

    private val lock = Any()
    private var server: ServerSocket? = null
    private var udp: DatagramSocket? = null
    private val links = ConcurrentHashMap<Int, Link>()
    @Volatile private var up: Link? = null
    @Volatile private var searchNo = 0
    @Volatile private var want = ""
    @Volatile private var wantUntil = 0L

    /** Tek bağlantı: okuyan ve yazan ayrı iş parçacıkları, oyun döngüsü hiç beklemez. */
    private inner class Link(val s: Socket, @Volatile var id: Int) {
        val out = LinkedBlockingQueue<ByteArray>()
        @Volatile var open = true

        fun send(b: ByteArray) {
            if (!open) return
            // Karşı taraf uzun süredir okumuyorsa kopmuş sayılır
            if (out.size > 3000) close() else out.add(b)
        }

        fun close() {
            open = false
            try { s.close() } catch (e: Exception) {}
        }

        fun start(first: (Msg) -> Boolean, end: () -> Unit) {
            s.tcpNoDelay = true
            thread(isDaemon = true, name = "ag-yaz") {
                try {
                    val o = s.getOutputStream()
                    val more = ArrayList<ByteArray>()
                    while (open) {
                        val b = out.poll(1, TimeUnit.SECONDS) ?: continue
                        more.clear()
                        more.add(b)
                        out.drainTo(more)
                        val all = ByteArray(more.sumOf { it.size })
                        var p = 0
                        for (x in more) { System.arraycopy(x, 0, all, p, x.size); p += x.size }
                        o.write(all)
                        o.flush()
                    }
                } catch (e: Exception) { close() }
            }
            thread(isDaemon = true, name = "ag-oku") {
                try {
                    val i = DataInputStream(BufferedInputStream(s.getInputStream()))
                    while (open) {
                        val n = i.readUnsignedShort()
                        if (n < 1) break
                        val type = i.readUnsignedByte()
                        val a = ByteArray(n - 1)
                        i.readFully(a)
                        val m = Msg(id, type, a)
                        if (!first(m)) inbox.add(m)
                    }
                } catch (e: Exception) {}
                close()
                end()
            }
        }
    }

    // ================= Odayı kuran =================

    fun host(map: Int, mode: Int, size: Int, diff: Int) {
        leave()
        error = ""
        try {
            val srv = ServerSocket()
            srv.reuseAddress = true
            srv.bind(InetSocketAddress(0))
            val u = UDP_PORTS.asList().firstNotNullOfOrNull { q: Int ->
                val x = DatagramSocket(null)
                try { x.reuseAddress = true; x.bind(InetSocketAddress(q)); x } catch (e: Exception) { x.close(); null }
            }
            if (u == null) { srv.close(); throw java.io.IOException() }
            val me = addresses()
            synchronized(lock) {
                server = srv
                udp = u
                links.clear()
                myId = 0
                playing = false
                code = if (me.isEmpty()) "" else codeOf(me[0].first.address)
                lobby = Lobby(map, mode, size, diff, listOf(Seat(name, 0, 0)))
                inbox.clear()
                role = HOST
            }
            onLock(true)
            thread(isDaemon = true, name = "ag-oda") { accept(srv) }
            thread(isDaemon = true, name = "ag-cevap") { answer(u, srv.localPort) }
        } catch (e: Exception) {
            leave()
            error = "Oda açılamadı. Wi-Fi açık mı?"
        }
    }

    private fun accept(srv: ServerSocket) {
        while (!srv.isClosed) {
            val s = try { srv.accept() } catch (e: Exception) { break }
            if (links.size >= MAX * 2) { try { s.close() } catch (e: Exception) {}; continue }
            val l = Link(s, -1)
            l.start({ m -> guest(l, m) }, { gone(l) })
        }
    }

    /** Odaya özel iletiler burada, ötekiler oyun döngüsünde işlenir. */
    private fun guest(l: Link, m: Msg): Boolean {
        if (l.id < 0) {
            if (m.type != HELLO) { l.close(); return true }
            val v = m.d.readInt()
            val n = clean(m.d.readUTF())
            synchronized(lock) {
                val b = lobby
                val no = if (role != HOST || b == null) "Oda kapandı" else if (v != VERSION) "İki telefonda da oyunun son sürümü olmalı" else if (playing) "Maç sürüyor, bitince katılabilirsin" else if (b.seats.size >= MAX) "Oda dolu" else ""
                if (no.isNotEmpty()) {
                    l.send(pack(DENY) { it.writeUTF(no) })
                    thread(isDaemon = true) { Thread.sleep(1500); l.close() }
                    return true
                }
                val id = (1 until MAX).first { k -> b!!.seats.none { it.owner == k } }
                l.id = id
                links[id] = l
                l.send(pack(WELCOME) { it.writeByte(id) })
                // Aynı ad varsa sonuna numara
                var nn = n
                var q = 2
                while (b!!.seats.any { it.name == nn }) nn = n.take(10) + " " + q++
                val t = if (b.seats.count { it.team == 0 } <= b.seats.count { it.team == 1 }) 0 else 1
                show(b.with(b.seats + Seat(nn, t, id)))
            }
            return true
        }
        if (m.type == TEAM) { swapTeam(l.id); return true }
        return false
    }

    private fun gone(l: Link) {
        if (l.id < 0) return
        synchronized(lock) {
            if (links[l.id] !== l) return
            links.remove(l.id)
            inbox.add(Msg(l.id, LOST, ByteArray(0)))
            lobby?.let { b -> show(b.with(b.seats.filter { it.owner != l.id })) }
        }
    }

    private fun Lobby.with(s: List<Seat>) = Lobby(map, mode, size, diff, s)

    private fun show(b: Lobby) {
        lobby = b
        if (role == HOST) send(pack(LOBBY) { b.write(it) })
    }

    /** Kuranın seçimi: harita, tür, kişi sayısı, bot zorluğu. */
    fun choose(map: Int, mode: Int, size: Int, diff: Int) = synchronized(lock) {
        val b = lobby
        if (role == HOST && b != null && !playing) show(Lobby(map, mode, size, diff, b.seats))
    }

    /** Kuran herkesin, katılan yalnız kendi takımını değiştirir. */
    fun swapTeam(id: Int) {
        if (role == GUEST) { if (id == myId) up?.send(pack(TEAM)); return }
        synchronized(lock) {
            val b = lobby ?: return
            if (role == HOST && !playing) show(b.with(b.seats.map { if (it.owner == id) Seat(it.name, 1 - it.team, id) else it }))
        }
    }

    fun kick(id: Int) {
        if (role == HOST && id > 0) links[id]?.close()
    }

    /** Maçı başlatır: yerleri dağıtır, herkese haritayı yükletir. */
    fun start() = synchronized(lock) {
        val b = lobby
        if (role != HOST || b == null || playing || b.problem().isNotEmpty()) return@synchronized
        playing = true
        val list = b.roster()
        val a = pack(START) { b.write(it, list) }
        inbox.add(Msg(0, START, a.copyOfRange(3, a.size)))
        send(a)
    }

    /** Maç bitti ya da bırakıldı: oda açık kalır. */
    fun toLobby() {
        if (role != HOST || !playing) return
        playing = false
        send(pack(TO_LOBBY))
    }

    val guests: Set<Int> get() = links.keys

    /** Arayanlara odayı bildirir. */
    private fun answer(u: DatagramSocket, port: Int) {
        val buf = ByteArray(64)
        while (!u.isClosed) try {
            val p = DatagramPacket(buf, buf.size)
            u.receive(p)
            if (!String(buf, 0, p.length, Charsets.UTF_8).startsWith("GNX?")) continue
            val b = lobby ?: continue
            val s = listOf(ANSWER, VERSION, port, code, b.map, b.mode, b.size, b.seats.size, if (playing) 1 else 0, name).joinToString("|").toByteArray(Charsets.UTF_8)
            u.send(DatagramPacket(s, s.size, p.address, p.port))
        } catch (e: Exception) { if (u.isClosed) break }
    }

    // ================= Arayan ve katılan =================

    /** Ağdaki odaları arar; bulunanlar found listesine düşer. */
    fun search() {
        if (searching || role != OFF) return
        searching = true
        val turnNo = ++searchNo
        found.clear()
        thread(isDaemon = true, name = "ag-ara") {
            try {
                DatagramSocket().use { u ->
                    u.broadcast = true
                    u.soTimeout = 150
                    var next = 0L
                    var turn = 0
                    while (searching && turnNo == searchNo) {
                        val now = System.nanoTime()
                        if (now >= next) { next = now + 1_000_000_000L; ask(u, turn++) }
                        for ((k, r) in found) if (now - r.seen > 4_500_000_000L) found.remove(k)
                        hear(u)
                        if (joining) tryWanted(now)
                    }
                }
            } catch (e: Exception) { error = "Ağa ulaşılamadı. Wi-Fi açık mı?" }
            if (turnNo == searchNo) searching = false
        }
    }

    private fun ask(u: DatagramSocket, turn: Int) {
        val q = ASK.toByteArray(Charsets.UTF_8)
        fun put(a: InetAddress) { for (n in UDP_PORTS) try { u.send(DatagramPacket(q, q.size, a, n)) } catch (e: Exception) {} }
        put(InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)))
        put(InetAddress.getByAddress(byteArrayOf(-1, -1, -1, -1)))
        for ((me, all) in addresses().take(3)) {
            all?.let { put(it) }
            val b = me.address
            val w = want
            if (joining && w.length == 5 && w.all { it in '0'..'9' }) {
                val k = w.toInt()
                if (k < 65536) put(InetAddress.getByAddress(byteArrayOf(b[0], b[1], (k shr 8).toByte(), k.toByte())))
            }
            if (turn % 3 == 1) sweep(b, q)
        }
    }

    @Volatile private var sweeping = false
    /** Son komşu taramasının süresi (ms). */
    @Volatile var sweepMs = 0L

    /**
     * Bazı modemler toplu yayını iletmez: komşu adreslere tek tek sorulur. Olmayan adreslere gönderim
     * saniyelerce bekletebilir; asıl aramayı durdurmasın diye kendi işinde ve kendi soketiyle çalışır.
     */
    private fun sweep(b: ByteArray, q: ByteArray) {
        if (sweeping) return
        sweeping = true
        thread(isDaemon = true, name = "ag-tara") {
            val t0 = System.nanoTime()
            try {
                DatagramSocket().use { u ->
                    u.soTimeout = 1
                    for (i in 1..254) {
                        if (!searching) break
                        val a = InetAddress.getByAddress(byteArrayOf(b[0], b[1], b[2], i.toByte()))
                        for (n in UDP_PORTS) try { u.send(DatagramPacket(q, q.size, a, n)) } catch (e: Exception) {}
                        if (i % 4 == 0) hear(u)
                    }
                    sweepMs = (System.nanoTime() - t0) / 1_000_000L
                    u.soTimeout = 100
                    for (i in 0 until 8) if (searching) hear(u)
                }
            } catch (e: Exception) {}
            sweeping = false
        }
    }

    private fun hear(u: DatagramSocket) {
        val buf = ByteArray(256)
        try {
            val p = DatagramPacket(buf, buf.size)
            u.receive(p)
            val f = String(buf, 0, p.length, Charsets.UTF_8).split("|", limit = 10)
            if (f.size < 10 || f[0] != ANSWER) return
            if (f[1].toInt() != VERSION) { error = "Yakında bir oda var ama oyunun sürümü farklı"; return }
            val c = f[3].filter { it in '0'..'9' }.take(5)
            val r = Room(p.address.hostAddress ?: return, f[2].toInt(), clean(f[9]), c, f[4].toInt().coerceIn(0, World.COUNT - 1), f[5].toInt().coerceIn(0, Game.MODES - 1), f[6].toInt().coerceIn(1, 4), f[7].toInt().coerceIn(1, MAX), f[8] == "1")
            // Aynı oda birkaç adresten cevap verebilir
            found[c + "|" + r.name] = r
        } catch (e: java.net.SocketTimeoutException) {
        } catch (e: NumberFormatException) {
        } catch (e: java.io.IOException) { Thread.sleep(50) }
    }

    /** Oda koduyla ya da kuranın adıyla girer. */
    fun joinBy(text: String) {
        want = text.trim()
        if (want.isEmpty()) return
        error = ""
        wantUntil = System.nanoTime() + 8_000_000_000L
        joining = true
        search()
    }

    private fun tryWanted(now: Long) {
        val w = want
        if (w.isEmpty()) return
        val r = found.values.firstOrNull { it.code == w } ?: found.values.firstOrNull { it.name.equals(w, true) } ?: found.values.firstOrNull { w.length >= 2 && it.name.contains(w, true) }
        if (r != null) { want = ""; join(r) }
        else if (now > wantUntil) { joining = false; want = ""; error = "“$w” bulunamadı. İkiniz de aynı Wi-Fi'de misiniz?" }
    }

    fun join(r: Room) {
        joining = true
        want = ""
        error = ""
        thread(isDaemon = true, name = "ag-gir") {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(r.ip, r.port), 4000)
                val l = Link(s, 0)
                l.send(pack(HELLO) { it.writeInt(VERSION); it.writeUTF(name) })
                l.start({ m -> room(l, m) }, { lost(l) })
                up = l
            } catch (e: Exception) { joining = false; error = "Odaya bağlanılamadı" }
        }
    }

    private fun room(l: Link, m: Msg): Boolean {
        when (m.type) {
            WELCOME -> synchronized(lock) { up = l; myId = m.d.readUnsignedByte(); searching = false; inbox.clear(); playing = false; role = GUEST; joining = false }
            DENY -> { error = m.d.readUTF().take(80); joining = false; l.close() }
            LOBBY -> lobby = Lobby.read(m.d)
            START -> { playing = true; return false }
            TO_LOBBY -> { playing = false; return false }
            else -> return role != GUEST
        }
        return true
    }

    private fun lost(l: Link) {
        joining = false
        if (up !== l || role != GUEST) return
        inbox.add(Msg(0, LOST, ByteArray(0)))
        error = "Odayla bağlantı koptu"
        clear()
    }

    // ================= Ortak =================

    /** Kuran herkese (except dışında), katılan kurana gönderir. */
    fun send(b: ByteArray, except: Int = -1) {
        if (role == HOST) { for ((id, l) in links) if (id != except) l.send(b) } else up?.send(b)
    }

    fun sendTo(id: Int, b: ByteArray) { links[id]?.send(b) }

    fun stopSearch() { searching = false; joining = false; want = "" }

    fun leave() {
        stopSearch()
        clear()
    }

    private fun clear() = synchronized(lock) {
        val was = role
        role = OFF
        playing = false
        lobby = null
        code = ""
        up?.close()
        up = null
        val old = links.values.toList()
        links.clear()
        for (l in old) l.close()
        try { server?.close() } catch (e: Exception) {}
        try { udp?.close() } catch (e: Exception) {}
        server = null
        udp = null
        if (was == HOST) onLock(false)
    }
}

/** Bir savaşçının ağdan giden hâli: saniyede 25 kez gönderilir. */
class NetState {
    var nid = 0
    var life = 0
    var flags = 0
    var air = 0
    /** Köşeden eğilme: -1 sol, 1 sağ. */
    var peek = 0
    val v = FloatArray(8)
    var crouch = 0f
    var slot = 0
    var primary: Weapon? = null
    var sidearm: Weapon? = null
    var heal = -1
    var hp = 0f
    var helmet = 0
    var vest = 0
    var helmetHp = 0f
    var vestHp = 0f
    var bag = 1
    /** Kıyafeti ve yaptığı hareket (-1: yok). */
    var look = 0
    var emote = -1
    val fit = IntArray(2)
    val mag = IntArray(2)
    val reserve = IntArray(2)
    val meds = IntArray(3)
    val sky = FloatArray(6)

    fun has(f: Int) = flags and f != 0

    fun of(f: Fighter, using: Boolean) {
        nid = f.nid
        life = f.life and 255
        flags = (if (f.onGround) GROUND else 0) or (if (f.hop) HOP else 0) or (if (f.crouchWanted) CROUCH else 0) or (if (f.reloadT > 0f) RELOAD else 0) or
            (if (f.protT > 0f) PROT else 0) or (if (using) USE else 0) or (if (f.proneWanted) PRONE else 0)
        air = f.air
        peek = if (f.peekWant > 0f) 1 else if (f.peekWant < 0f) -1 else 0
        v[0] = f.x; v[1] = f.y; v[2] = f.z; v[3] = f.yaw; v[4] = f.pitch; v[5] = f.vx; v[6] = f.vy; v[7] = f.vz
        slot = f.slot
        primary = f.primary
        sidearm = f.sidearm
        heal = if (f.healT > 0f) f.healKind else -1
        hp = f.hp
        helmet = f.helmet; vest = f.vest; helmetHp = f.helmetHp; vestHp = f.vestHp
        bag = f.bag
        look = f.look; emote = f.emote
        for (i in 0..1) { fit[i] = f.fit[i]; mag[i] = f.mag[i]; reserve[i] = f.reserve[i] }
        for (i in 0..2) meds[i] = f.meds[i]
        sky[0] = f.open; sky[1] = f.airYaw; sky[2] = f.leanF; sky[3] = f.leanR; sky[4] = f.tilt; sky[5] = f.dive
    }

    fun write(o: DataOutputStream) {
        o.writeByte(nid); o.writeByte(life); o.writeByte(flags); o.writeByte(air or ((peek + 1) shl 2))
        for (x in v) o.writeFloat(x)
        o.writeByte(slot); o.writeByte(code(primary)); o.writeByte(code(sidearm)); o.writeByte(heal)
        o.writeShort((hp * 100f).toInt().let { if (it == 0 && hp > 0f) 1 else it })
        o.writeByte(helmet); o.writeByte(vest); o.writeShort(helmetHp.toInt()); o.writeShort(vestHp.toInt()); o.writeByte(bag); o.writeByte((look and 15) or ((emote + 1) shl 4))
        for (i in 0..1) { o.writeByte(fit[i]); o.writeShort(mag[i]); o.writeShort(reserve[i]) }
        for (m in meds) o.writeByte(m)
        if (air > 0) for (x in sky) o.writeFloat(x)
    }

    fun read(d: DataInputStream) {
        nid = d.readUnsignedByte(); life = d.readUnsignedByte(); flags = d.readUnsignedByte(); val a = d.readUnsignedByte(); air = a and 3; peek = ((a shr 2 and 3) - 1).coerceIn(-1, 1)
        for (i in v.indices) v[i] = num(d.readFloat())
        slot = d.readUnsignedByte().coerceIn(0, 3); primary = gun(d.readUnsignedByte()); sidearm = gun(d.readUnsignedByte()); heal = d.readByte().toInt().coerceIn(-1, 2)
        hp = d.readShort() / 100f
        helmet = d.readUnsignedByte().coerceIn(0, 3); vest = d.readUnsignedByte().coerceIn(0, 3); helmetHp = d.readShort().toFloat(); vestHp = d.readShort().toFloat(); bag = d.readUnsignedByte().coerceIn(1, 3)
        val l = d.readUnsignedByte(); look = (l and 15).coerceAtMost(Career.KITS.size - 1); emote = ((l shr 4) - 1).coerceAtMost(Career.MOVES.size - 1)
        for (i in 0..1) { fit[i] = d.readByte().toInt().coerceIn(-1, 5); mag[i] = d.readShort().toInt().coerceIn(0, 200); reserve[i] = d.readShort().toInt().coerceIn(0, 999) }
        for (i in 0..2) meds[i] = d.readUnsignedByte()
        if (air > 0) for (i in sky.indices) sky[i] = num(d.readFloat())
    }

    companion object {
        const val GROUND = 1
        const val HOP = 2
        const val CROUCH = 4
        const val RELOAD = 8
        const val PROT = 16
        const val USE = 32
        const val PRONE = 64

        /** Bozuk sayı oyunu bozmasın. */
        fun num(x: Float) = if (x.isNaN() || x.isInfinite()) 0f else x.coerceIn(-2000f, 2000f)
        fun code(w: Weapon?) = if (w == null) 0 else w.id + if (w.gold) 101 else 1
        fun gun(c: Int): Weapon? = if (c == 0) null else if (c > 100) Weapons.gold.firstOrNull { it.id == c - 101 } else Weapons.byId(c - 1)
    }
}
