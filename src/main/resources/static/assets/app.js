(() => {
    "use strict";

    // ---------- Durum ----------
    let token = null;
    let currentUser = null;
    let checkpoints = [];
    let incidents = [];
    let incidentFilter = "ALL";
    let hasLoaded = false;
    let noticeTimer = null;

    const $ = (selector) => document.querySelector(selector);
    const MANAGER_ROLES = ["ADMIN", "SHIFT_SUPERVISOR"];
    const isManager = () => Boolean(currentUser) && MANAGER_ROLES.includes(currentUser.role);

    // ---------- Türkçe etiketler ----------
    const ROLE_LABELS = { ADMIN: "Yönetici", SHIFT_SUPERVISOR: "Vardiya sorumlusu", FIELD_STAFF: "Saha personeli" };
    const STATUS_LABELS = { OPEN: "Açık", IN_PROGRESS: "İşlemde", RESOLVED: "Çözüldü" };
    const PRIORITY_LABELS = { LOW: "Düşük", MEDIUM: "Orta", HIGH: "Yüksek", CRITICAL: "Kritik" };
    const PRIORITY_RANK = { CRITICAL: 3, HIGH: 2, MEDIUM: 1, LOW: 0 };
    const CATEGORY_LABELS = {
        SECURITY_BREACH: "Güvenlik ihlali",
        EQUIPMENT_FAILURE: "Ekipman arızası",
        DELAY: "Gecikme",
        OTHER: "Diğer"
    };
    const PHASES = {
        live: { label: "Devam ediyor", css: "status-live" },
        upcoming: { label: "Yaklaşan", css: "status-upcoming" },
        done: { label: "Tamamlandı", css: "status-done" }
    };

    // ---------- API ----------
    const api = async (path, options = {}) => {
        const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
        if (token) headers.Authorization = `Bearer ${token}`;
        const response = await fetch(path, { ...options, headers });
        if (response.status === 401) {
            signOut();
            const expired = "Oturumunuz sona erdi. Lütfen yeniden giriş yapın.";
            $("#login-message").textContent = expired;
            throw new Error(expired);
        }
        if (!response.ok) {
            let message = `İstek başarısız (${response.status})`;
            if (response.status === 403) message = "Bu işlem için yetkiniz yok.";
            try {
                const body = await response.json();
                message = body.detail || body.message || message;
            } catch (_) {
                // Yanıt gövdesi boş olabilir (örneğin 403).
            }
            throw new Error(message);
        }
        if (response.status === 204) return null;
        return response.json();
    };

    // ---------- Yardımcılar ----------
    const escapeHtml = (value) => String(value ?? "").replace(/[&<>"']/g, (character) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);

    const dateTimeFormat = new Intl.DateTimeFormat("tr-TR", { dateStyle: "medium", timeStyle: "short" });
    const formatDate = (value) => value ? dateTimeFormat.format(new Date(value)) : "—";

    const relativeFormat = new Intl.RelativeTimeFormat("tr", { numeric: "auto" });
    const relativeTime = (value) => {
        if (!value) return "";
        const diff = new Date(value).getTime() - Date.now();
        if (Number.isNaN(diff)) return "";
        if (Math.abs(diff) < 60000) return "az önce";
        const minutes = Math.round(diff / 60000);
        if (Math.abs(minutes) < 60) return relativeFormat.format(minutes, "minute");
        const hours = Math.round(diff / 3600000);
        if (Math.abs(hours) < 24) return relativeFormat.format(hours, "hour");
        const days = Math.round(diff / 86400000);
        if (Math.abs(days) < 30) return relativeFormat.format(days, "day");
        return "";
    };

    const formatDuration = (start, end) => {
        const total = Math.max(0, Math.round((new Date(end) - new Date(start)) / 60000));
        const hours = Math.floor(total / 60);
        const minutes = total % 60;
        if (hours && minutes) return `${hours} sa ${minutes} dk`;
        return hours ? `${hours} sa` : `${minutes} dk`;
    };

    const initialsOf = (name) => {
        const parts = String(name ?? "").trim().split(/\s+/).filter(Boolean);
        if (!parts.length) return "?";
        const first = Array.from(parts[0]);
        const letters = parts.length === 1
            ? first.slice(0, 2)
            : [first[0], Array.from(parts[parts.length - 1])[0]];
        return letters.join("").toLocaleUpperCase("tr-TR");
    };

    const setHint = (selector, text, tone = "") => {
        const element = $(selector);
        element.textContent = text;
        element.classList.toggle("is-alert", tone === "alert");
        element.classList.toggle("is-good", tone === "good");
    };

    const emptyState = (title, text = "") =>
        `<div class="empty-state"><strong>${escapeHtml(title)}</strong>${escapeHtml(text)}</div>`;

    // ---------- Saat ----------
    const timeFormat = new Intl.DateTimeFormat("tr-TR", { hour: "2-digit", minute: "2-digit", second: "2-digit" });
    const dateFormat = new Intl.DateTimeFormat("tr-TR", { weekday: "short", day: "numeric", month: "short" });
    const tickClock = () => {
        const date = new Date();
        $("#clock-time").textContent = timeFormat.format(date);
        $("#clock-date").textContent = dateFormat.format(date);
    };
    tickClock();
    setInterval(tickClock, 1000);

    // ---------- Bildirim ----------
    // type: "success" (yeşil) veya varsayılan uyarı/hata (amber)
    const showNotice = (message, type = "warning") => {
        const notice = $("#notice");
        clearTimeout(noticeTimer);
        notice.textContent = message;
        notice.classList.toggle("success", type === "success");
        notice.hidden = !message;
        if (message && type === "success") {
            noticeTimer = setTimeout(() => showNotice(""), 4500);
        }
    };

    // ---------- Oturum ----------
    const showDashboard = (user) => {
        currentUser = user;
        $("#login-panel").hidden = true;
        $("#dashboard").hidden = false;
        $("#account").hidden = false;
        $("#account-name").textContent = user.displayName;
        $("#account-role").textContent = (ROLE_LABELS[user.role] || String(user.role).replaceAll("_", " "))
            .toLocaleUpperCase("tr-TR");
        $("#account-avatar").textContent = initialsOf(user.displayName);
        $("#account-avatar").title = user.displayName || "";
        document.querySelectorAll(".role-manager").forEach((form) => {
            form.hidden = !isManager();
        });
    };

    function signOut() {
        token = null;
        currentUser = null;
        checkpoints = [];
        incidents = [];
        incidentFilter = "ALL";
        hasLoaded = false;
        showNotice("");
        $("#password").value = "";
        $("#password").type = "password";
        $("#toggle-password").textContent = "Göster";
        $("#toggle-password").setAttribute("aria-pressed", "false");
        $("#dashboard").hidden = true;
        $("#account").hidden = true;
        $("#login-panel").hidden = false;
        syncFilterChips();
    }

    // ---------- Yükleme iskeleti ----------
    const LIST_SELECTORS = ["#shifts-list", "#checkpoints-list", "#patrols-list", "#incidents-list"];
    const showSkeletons = () => LIST_SELECTORS.forEach((selector) => {
        const list = $(selector);
        list.setAttribute("aria-busy", "true");
        list.innerHTML = '<div class="skeleton"></div><div class="skeleton"></div>';
    });
    const showLoadError = () => LIST_SELECTORS.forEach((selector) => {
        const list = $(selector);
        list.removeAttribute("aria-busy");
        list.innerHTML = emptyState("Veriler yüklenemedi", "Bağlantıyı kontrol edip “Yenile” düğmesine basın.");
    });

    // ---------- Vardiyalar ----------
    const shiftPhase = (shift) => {
        const now = Date.now();
        const start = new Date(shift.startAt).getTime();
        const end = new Date(shift.endAt).getTime();
        if (now >= start && now <= end) return "live";
        return now < start ? "upcoming" : "done";
    };

    const renderShifts = (shifts) => {
        $("#shift-count").textContent = shifts.length;
        const rank = { live: 0, upcoming: 1, done: 2 };
        const decorated = shifts.map((shift) => ({ shift, phase: shiftPhase(shift) })).sort((a, b) => {
            if (a.phase !== b.phase) return rank[a.phase] - rank[b.phase];
            const diff = new Date(a.shift.startAt) - new Date(b.shift.startAt);
            return a.phase === "done" ? -diff : diff;
        });
        const live = decorated.filter((item) => item.phase === "live").length;
        const upcoming = decorated.filter((item) => item.phase === "upcoming").length;
        if (live) setHint("#shift-hint", `${live} vardiya şu an aktif`, "good");
        else if (upcoming) setHint("#shift-hint", `${upcoming} yaklaşan vardiya`);
        else setHint("#shift-hint", "Planlanan operasyonlar");

        const emptyText = isManager()
            ? "Aşağıdaki formdan ilk vardiyayı planlayabilirsiniz."
            : "Vardiya planlandığında burada görünecek.";
        $("#shifts-list").innerHTML = decorated.length ? decorated.map(({ shift, phase }) => `
            <article class="record-item ${phase === "live" ? "is-live" : ""} ${phase === "done" ? "is-done" : ""}">
                <div class="record-top"><span class="record-title">${escapeHtml(shift.title)}</span><span class="status ${PHASES[phase].css}">${PHASES[phase].label}</span></div>
                <div class="record-meta"><span class="shift-place">${escapeHtml(shift.location)}</span> · ${formatDate(shift.startAt)} – ${formatDate(shift.endAt)} · ${formatDuration(shift.startAt, shift.endAt)}</div>
                ${shift.notes ? `<p class="record-note">${escapeHtml(shift.notes)}</p>` : ""}
            </article>`).join("") : emptyState("Henüz vardiya yok", emptyText);
    };

    // ---------- Kontrol noktaları ----------
    const renderCheckpoints = () => {
        const active = checkpoints.filter((checkpoint) => checkpoint.active);
        const inactiveCount = checkpoints.length - active.length;
        $("#checkpoint-count").textContent = active.length;
        if (inactiveCount) setHint("#checkpoint-hint", `${inactiveCount} nokta pasif`);
        else if (checkpoints.length) setHint("#checkpoint-hint", "Tüm noktalar aktif", "good");
        else setHint("#checkpoint-hint", "Kontrol noktası");

        const manager = isManager();
        $("#checkpoints-list").innerHTML = checkpoints.length ? checkpoints.map((checkpoint) => `
            <article class="record-item ${checkpoint.active ? "" : "is-inactive"}">
                <div class="record-top"><span class="record-title">${escapeHtml(checkpoint.name)}</span><span class="status ${checkpoint.active ? "status-resolved" : "status-muted"}">${checkpoint.active ? "Aktif" : "Pasif"}</span></div>
                <div class="record-meta">${escapeHtml(checkpoint.locationDescription)}</div>
                ${manager ? `<div class="record-foot"><span class="record-meta">Eklendi: ${formatDate(checkpoint.createdAt)}</span>
                    <button class="mini-button" type="button" data-checkpoint-id="${escapeHtml(checkpoint.id)}" data-make-active="${checkpoint.active ? "false" : "true"}">${checkpoint.active ? "Pasife al" : "Aktifleştir"}</button></div>` : ""}
            </article>`).join("") : emptyState("Henüz kontrol noktası yok",
            manager ? "Aşağıdan ilk noktayı ekleyin." : "Nokta eklendiğinde burada görünecek.");

        // Devriye formundaki seçimi yenileme sırasında koru.
        const select = $("#patrol-form [name=checkpointId]");
        const previous = select.value;
        select.innerHTML = active.map((checkpoint) =>
            `<option value="${escapeHtml(checkpoint.id)}">${escapeHtml(checkpoint.name)}</option>`).join("");
        if (previous && active.some((checkpoint) => String(checkpoint.id) === previous)) select.value = previous;
        $("#patrol-form button[type=submit]").disabled = active.length === 0;
    };

    // ---------- Devriye kayıtları ----------
    const renderPatrols = (logs) => {
        $("#patrol-count").textContent = logs.length;
        const sorted = [...logs].sort((a, b) => new Date(b.visitedAt) - new Date(a.visitedAt));
        if (sorted.length) setHint("#patrol-hint", `Son kayıt: ${relativeTime(sorted[0].visitedAt) || formatDate(sorted[0].visitedAt)}`);
        else setHint("#patrol-hint", "Tamamlanan kontroller");
        $("#patrols-list").innerHTML = sorted.length ? sorted.slice(0, 8).map((log) => `
            <article class="record-item">
                <div class="record-top"><span class="record-title">${escapeHtml(log.checkpointName)}</span><span class="status">${formatDate(log.visitedAt)}</span></div>
                <div class="record-meta">${escapeHtml(log.displayName)}${relativeTime(log.visitedAt) ? ` · ${escapeHtml(relativeTime(log.visitedAt))}` : ""}</div>
                ${log.note ? `<p class="record-note">${escapeHtml(log.note)}</p>` : ""}
            </article>`).join("") : emptyState("Henüz devriye kaydı yok", "İlk kontrolü aşağıdaki formdan kaydedin.");
    };

    // ---------- Olaylar ----------
    const sortIncidents = (list) => [...list].sort((a, b) => {
        const aDone = a.status === "RESOLVED" ? 1 : 0;
        const bDone = b.status === "RESOLVED" ? 1 : 0;
        if (aDone !== bDone) return aDone - bDone;
        const byPriority = (PRIORITY_RANK[b.priority] ?? 0) - (PRIORITY_RANK[a.priority] ?? 0);
        if (byPriority) return byPriority;
        return new Date(b.occurredAt) - new Date(a.occurredAt);
    });

    function syncFilterChips() {
        document.querySelectorAll("#incident-filters .filter-chip").forEach((chip) => {
            const active = chip.dataset.filter === incidentFilter;
            chip.classList.toggle("is-active", active);
            chip.setAttribute("aria-pressed", String(active));
        });
    }

    const renderIncidents = () => {
        const open = incidents.filter((incident) => incident.status !== "RESOLVED");
        const criticalOpen = open.filter((incident) => incident.priority === "CRITICAL").length;
        $("#incident-count").textContent = open.length;
        if (criticalOpen) setHint("#incident-hint", `${criticalOpen} kritik olay açık`, "alert");
        else if (!incidents.length || !open.length) setHint("#incident-hint", "Açık olay yok", "good");
        else setHint("#incident-hint", "Takip gerektiren kayıtlar");

        const counts = { ALL: incidents.length, OPEN: 0, IN_PROGRESS: 0, RESOLVED: 0 };
        incidents.forEach((incident) => { if (incident.status in counts) counts[incident.status] += 1; });
        Object.entries(counts).forEach(([key, value]) => { $(`#filter-count-${key}`).textContent = value; });
        syncFilterChips();

        const visible = sortIncidents(incidentFilter === "ALL"
            ? incidents
            : incidents.filter((incident) => incident.status === incidentFilter));
        const manager = isManager();
        $("#incidents-list").innerHTML = visible.length ? visible.map((incident) => {
            const statusClass = String(incident.status).toLowerCase().replaceAll("_", "-");
            const priorityKey = String(incident.priority ?? "").toLowerCase();
            const priorityClass = PRIORITY_RANK[incident.priority] !== undefined ? `priority-${priorityKey}` : "";
            const statusLabel = STATUS_LABELS[incident.status] || incident.status;
            const priorityLabel = PRIORITY_LABELS[incident.priority] || incident.priority;
            const categoryLabel = CATEGORY_LABELS[incident.category] || incident.category;
            const controls = manager ? `<select class="incident-status" data-incident-id="${escapeHtml(incident.id)}" aria-label="Olay durumu">
                <option value="OPEN" ${incident.status === "OPEN" ? "selected" : ""}>Açık</option>
                <option value="IN_PROGRESS" ${incident.status === "IN_PROGRESS" ? "selected" : ""}>İşlemde</option>
                <option value="RESOLVED" ${incident.status === "RESOLVED" ? "selected" : ""}>Çözüldü</option>
            </select>` : "";
            const ago = relativeTime(incident.occurredAt);
            return `<article class="record-item ${incident.status === "OPEN" ? "is-open" : ""}">
                <div class="record-top"><span class="record-title">${escapeHtml(incident.title)}</span><span class="badges"><span class="status ${priorityClass}">${escapeHtml(priorityLabel)}</span><span class="status status-${escapeHtml(statusClass)}">${escapeHtml(statusLabel)}</span></span></div>
                <div class="record-meta">${escapeHtml(incident.location)} · ${formatDate(incident.occurredAt)}${ago ? ` (${escapeHtml(ago)})` : ""}</div>
                <p class="record-note">${escapeHtml(incident.description)}</p>
                ${categoryLabel ? `<div class="tag-row"><span class="tag">${escapeHtml(categoryLabel)}</span></div>` : ""}
                <div class="record-foot"><span class="record-meta">Bildiren: ${escapeHtml(incident.reportedByName)}</span>${controls}</div>
            </article>`;
        }).join("") : incidents.length
            ? emptyState("Bu filtreyle eşleşen olay yok", "Başka bir durum seçmeyi deneyin.")
            : emptyState("Henüz olay kaydı yok", "Bir sorun olduğunda aşağıdaki formdan bildirebilirsiniz.");
    };

    // ---------- Veri yükleme ----------
    async function loadData({ keepNotice = false, silent = false } = {}) {
        if (!currentUser) return;
        if (!keepNotice && !silent) showNotice("");
        const refresh = $("#refresh");
        if (!silent) refresh.classList.add("is-loading");
        if (!hasLoaded) showSkeletons();
        try {
            const [shifts, checkpointData, patrols, incidentData] = await Promise.all([
                api("/api/shifts"), api("/api/checkpoints"), api("/api/patrol-logs"), api("/api/incidents")
            ]);
            if (!currentUser) return;
            checkpoints = checkpointData;
            incidents = incidentData;
            LIST_SELECTORS.forEach((selector) => $(selector).removeAttribute("aria-busy"));
            renderShifts(shifts);
            renderCheckpoints();
            renderPatrols(patrols);
            renderIncidents();
            hasLoaded = true;
        } catch (error) {
            if (!currentUser) return;
            if (!hasLoaded) showLoadError();
            if (!silent) showNotice(error.message);
        } finally {
            refresh.classList.remove("is-loading");
        }
    }

    // ---------- Formlar ----------
    const asLocalDateTime = (date) => {
        const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
        return local.toISOString().slice(0, 16);
    };

    const submitJsonForm = (formId, path, makePayload, successMessage, afterSuccess = () => {}) => {
        $(formId).addEventListener("submit", async (event) => {
            event.preventDefault();
            const form = event.currentTarget;
            if (form.dataset.busy) return;
            const button = form.querySelector("button[type=submit]");
            form.dataset.busy = "1";
            button.classList.add("is-busy");
            try {
                const payload = makePayload(new FormData(form));
                await api(path, { method: "POST", body: JSON.stringify(payload) });
                form.reset();
                afterSuccess();
                showNotice(successMessage, "success");
                await loadData({ keepNotice: true });
            } catch (error) {
                showNotice(error.message);
            } finally {
                delete form.dataset.busy;
                button.classList.remove("is-busy");
            }
        });
    };

    // Form reset() sonrası varsayılan tarih/saat değerlerini yeniden doldurur.
    function setShiftDefaults() {
        const now = new Date();
        $("#shift-form [name=startAt]").value = asLocalDateTime(new Date(now.getTime() + 60 * 60 * 1000));
        $("#shift-form [name=endAt]").value = asLocalDateTime(new Date(now.getTime() + 9 * 60 * 60 * 1000));
    }

    function setPatrolDefaults() {
        $("#patrol-form [name=visitedAt]").value = asLocalDateTime(new Date());
    }

    submitJsonForm("#shift-form", "/api/shifts", (data) => {
        if (new Date(data.get("endAt")) <= new Date(data.get("startAt"))) {
            throw new Error("Bitiş zamanı başlangıç zamanından sonra olmalıdır.");
        }
        return {
            title: data.get("title"), location: data.get("location"),
            startAt: data.get("startAt"), endAt: data.get("endAt"), notes: data.get("notes") || null
        };
    }, "Vardiya oluşturuldu.", setShiftDefaults);

    submitJsonForm("#checkpoint-form", "/api/checkpoints", (data) => ({
        name: data.get("name"), locationDescription: data.get("locationDescription")
    }), "Kontrol noktası eklendi.");

    submitJsonForm("#patrol-form", "/api/patrol-logs", (data) => ({
        checkpointId: Number(data.get("checkpointId")), visitedAt: data.get("visitedAt"),
        note: data.get("note") || null
    }), "Devriye kaydı gönderildi.", setPatrolDefaults);

    submitJsonForm("#incident-form", "/api/incidents", (data) => ({
        title: data.get("title"), category: data.get("category"), priority: data.get("priority"),
        location: data.get("location"), description: data.get("description")
    }), "Olay bildirildi.");

    // ---------- Liste etkileşimleri (olay delegasyonu) ----------
    $("#incident-filters").addEventListener("click", (event) => {
        const chip = event.target.closest(".filter-chip");
        if (!chip) return;
        incidentFilter = chip.dataset.filter;
        renderIncidents();
    });

    $("#incidents-list").addEventListener("change", async (event) => {
        const select = event.target.closest(".incident-status");
        if (!select) return;
        select.disabled = true;
        try {
            await api(`/api/incidents/${select.dataset.incidentId}/status`, {
                method: "PATCH", body: JSON.stringify({ status: select.value })
            });
            showNotice("Olay durumu güncellendi.", "success");
        } catch (error) {
            showNotice(error.message);
        }
        await loadData({ keepNotice: true });
    });

    $("#checkpoints-list").addEventListener("click", async (event) => {
        const button = event.target.closest("[data-checkpoint-id]");
        if (!button) return;
        button.disabled = true;
        try {
            await api(`/api/checkpoints/${button.dataset.checkpointId}/active`, {
                method: "PATCH", body: JSON.stringify({ active: button.dataset.makeActive === "true" })
            });
            showNotice(button.dataset.makeActive === "true" ? "Kontrol noktası aktifleştirildi." : "Kontrol noktası pasife alındı.", "success");
        } catch (error) {
            showNotice(error.message);
        }
        await loadData({ keepNotice: true });
    });

    // ---------- Giriş ----------
    if (["localhost", "127.0.0.1", "[::1]"].includes(location.hostname)) {
        $("#login-hint").hidden = false; // Demo bilgisi yalnızca yerel geliştirmede görünür.
    }

    $("#toggle-password").addEventListener("click", (event) => {
        const input = $("#password");
        const show = input.type === "password";
        input.type = show ? "text" : "password";
        event.currentTarget.textContent = show ? "Gizle" : "Göster";
        event.currentTarget.setAttribute("aria-pressed", String(show));
        event.currentTarget.setAttribute("aria-label", show ? "Parolayı gizle" : "Parolayı göster");
    });

    $("#login-form").addEventListener("submit", async (event) => {
        event.preventDefault();
        const form = event.currentTarget;
        const message = $("#login-message");
        const button = form.querySelector("button[type=submit]");
        if (button.classList.contains("is-busy")) return;
        message.textContent = "";
        button.classList.add("is-busy");
        const formData = new FormData(form);
        let result;
        try {
            const response = await fetch("/api/auth/login", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ username: formData.get("username"), password: formData.get("password") })
            });
            if ([400, 401, 403].includes(response.status)) throw new Error("Kullanıcı adı veya parola hatalı.");
            if (!response.ok) throw new Error(`Giriş şu anda yapılamıyor (${response.status}). Lütfen tekrar deneyin.`);
            result = await response.json();
        } catch (error) {
            message.textContent = error instanceof TypeError
                ? "Sunucuya ulaşılamıyor. Bağlantınızı kontrol edin."
                : error.message;
            return;
        } finally {
            button.classList.remove("is-busy");
        }
        token = result.accessToken;
        showDashboard(result);
        await loadData();
    });

    $("#logout").addEventListener("click", signOut);
    $("#refresh").addEventListener("click", () => loadData());

    // Panel açıkken ve sekme görünürken verileri 30 sn'de bir sessizce yenile.
    setInterval(() => {
        if (currentUser && !document.hidden) loadData({ keepNotice: true, silent: true });
    }, 30000);

    setShiftDefaults();
    setPatrolDefaults();
})();
