(function () {
    const chat = document.getElementById("gzThread");
    const welcome = document.getElementById("gzWelcome");
    const form = document.getElementById("gzForm");
    const input = document.getElementById("gzInput");
    const sendBtn = document.getElementById("gzSend");
    const fileInput = document.getElementById("gzPdf");
    const attachContainer = document.getElementById("gzAttachContainer");
    const micBtn = document.getElementById("gzMic");
    const sidebar = document.getElementById("gzSidebar");
    const overlay = document.getElementById("gzOverlay");
    const newChatBtn = document.getElementById("gzNewChat");
    const collapseBtn = document.getElementById("gzSidebarCollapseBtn");
    const mainToggle = document.getElementById("gzMainToggle");
    const typewriterEl = document.getElementById("typewriterText");
    const cursorEl = document.getElementById("typewriterCursor");
    const historyList = document.getElementById("gzHistoryList");

    let selectedFiles = [];
    let hablando = false;
    let reconocimiento = null;
    let typewriterTimeout;
    let currentConversation = [];
    let currentConversationId = null;

    const phrasePrefix = "Hola, me llamo ";
    const phraseHighlight = "Godzila";
    const phraseSuffix = " 🦖";
    const highlightClass = "bg-gradient-to-r from-emerald-600 via-teal-500 to-lime-600 bg-clip-text text-transparent";

    // Configurar worker de PDF.js si está cargado
    if (window.pdfjsLib) {
        pdfjsLib.GlobalWorkerOptions.workerSrc = "https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js";
    }

    function icono(nombre) {
        const icons = {
            copy: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>',
            speak: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14M15.54 8.46a5 5 0 0 1 0 7.07"/></svg>',
            stop: '<svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="6" width="12" height="12" rx="2"/></svg>',
            godzila: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none"><path d="M4 18c2-6 5-10 8-11 1 3 2 5 4 6-3 1-5 3-6 7H4z" fill="#059669"/><path d="M13 7c1.5-2 3-3 5-3 .2 2-.2 4-1.5 5.5C15 10 14 9 13 7z" fill="#84cc16"/></svg>',
            user: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="8" r="4"/><path d="M4 20c1.5-4 5-6 8-6s6.5 2 8 6"/></svg>',
            file: '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline></svg>'
        };
        return icons[nombre] || "";
    }

    function actualizarEnvio() {
        sendBtn.disabled = !input.value.trim() && selectedFiles.length === 0;
    }

    function autoResize(textarea) {
        const campo = textarea || input;
        campo.style.height = "auto";
        campo.style.height = Math.min(campo.scrollHeight, 140) + "px";
        actualizarEnvio();
    }

    function fillPrompt(text) {
        input.value = text;
        input.focus();
        autoResize(input);
        sendBtn.disabled = false;
    }

    /* ═══════════════════════════════════════════════════
       GESTIÓN DE MÚLTIPLES ARCHIVOS (PDF, TXT, MD, etc.)
       ═══════════════════════════════════════════════════ */
    function renderAttachedFiles() {
        if (!attachContainer) return;
        attachContainer.innerHTML = "";

        if (selectedFiles.length === 0) {
            attachContainer.classList.add("hidden");
            attachContainer.classList.remove("flex");
            actualizarEnvio();
            return;
        }

        attachContainer.classList.remove("hidden");
        attachContainer.classList.add("flex");

        selectedFiles.forEach((file, index) => {
            const pill = document.createElement("div");
            pill.className = "inline-flex items-center gap-1.5 px-2.5 py-1 bg-white border border-emerald-300 rounded-lg shadow-sm text-xs text-emerald-950 font-medium";

            const ext = file.name.split(".").pop().toUpperCase();
            const sizeKb = (file.size / 1024).toFixed(0);

            pill.innerHTML = `
                ${icono("file")}
                <span class="max-w-[140px] truncate" title="${file.name}">${file.name}</span>
                <span class="text-[10px] text-emerald-600 bg-emerald-50 px-1 rounded">${ext} · ${sizeKb}KB</span>
                <button type="button" class="text-slate-400 hover:text-rose-600 font-bold ml-1 transition-colors" data-idx="${index}" title="Quitar archivo">×</button>
            `;

            pill.querySelector("button").addEventListener("click", function () {
                const idx = parseInt(this.getAttribute("data-idx"), 10);
                selectedFiles.splice(idx, 1);
                renderAttachedFiles();
            });

            attachContainer.appendChild(pill);
        });

        actualizarEnvio();
    }

    function handleFileSelect(evento) {
        const files = Array.from(evento.target.files || []);
        if (files.length === 0) return;

        // Agregar archivos nuevos evitando duplicados por nombre y tamaño
        files.forEach(f => {
            if (!selectedFiles.some(existing => existing.name === f.name && existing.size === f.size)) {
                selectedFiles.push(f);
            }
        });

        fileInput.value = "";
        renderAttachedFiles();
    }

    async function extractTextFromFile(file) {
        const fileName = file.name.toLowerCase();

        // 1. Si es PDF, usar PDF.js
        if (fileName.endsWith(".pdf") && window.pdfjsLib) {
            try {
                const arrayBuffer = await file.arrayBuffer();
                const pdf = await pdfjsLib.getDocument({ data: arrayBuffer }).promise;
                let fullText = "";

                for (let pageNum = 1; pageNum <= pdf.numPages; pageNum++) {
                    const page = await pdf.getPage(pageNum);
                    const textContent = await page.getTextContent();
                    const pageStrings = textContent.items.map(item => item.str).join(" ");
                    fullText += `\n[Página ${pageNum}]\n` + pageStrings;
                }

                return fullText.trim();
            } catch (err) {
                console.warn("Fallo lectura con PDF.js, intentando como texto plano:", err);
            }
        }

        // 2. Para TXT, MD, CSV, JSON o fallback
        return await file.text();
    }

    /* ═══════════════════════════════════════════════════
       HISTORIAL DINÁMICO EN LOCALSTORAGE (SIN MOCK DATA)
       ═══════════════════════════════════════════════════ */
    function loadHistory() {
        try {
            return JSON.parse(localStorage.getItem("gz_conversations") || "[]");
        } catch {
            return [];
        }
    }

    function saveHistory(history) {
        try {
            localStorage.setItem("gz_conversations", JSON.stringify(history));
        } catch (e) {
            console.error("No se pudo guardar el historial:", e);
        }
    }

    function renderHistoryUI() {
        if (!historyList) return;
        const history = loadHistory();
        historyList.innerHTML = "";

        if (history.length === 0) {
            historyList.innerHTML = `
                <div class="text-center py-8 text-slate-400 text-xs font-medium" id="gzEmptyHistory">
                    <svg class="mx-auto mb-2 text-slate-300" fill="none" height="24" stroke="currentColor" stroke-width="1.8" viewBox="0 0 24 24" width="24">
                        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"></path>
                    </svg>
                    Sin conversaciones aún
                </div>
            `;
            return;
        }

        history.forEach((conv, idx) => {
            const btn = document.createElement("div");
            btn.className = "group flex items-center justify-between px-3 py-2.5 rounded-xl bg-white border border-slate-200/80 hover:border-emerald-300 text-slate-700 hover:text-emerald-950 font-medium text-xs shadow-sm transition-all cursor-pointer";
            
            const titleSpan = document.createElement("span");
            titleSpan.className = "truncate flex-1 font-semibold";
            titleSpan.textContent = conv.title || `Conversación ${idx + 1}`;

            const deleteBtn = document.createElement("button");
            deleteBtn.type = "button";
            deleteBtn.className = "text-slate-300 hover:text-rose-500 p-1 opacity-0 group-hover:opacity-100 transition-opacity";
            deleteBtn.title = "Eliminar conversación";
            deleteBtn.innerHTML = "×";
            deleteBtn.addEventListener("click", function (e) {
                e.stopPropagation();
                const updated = loadHistory().filter(c => c.id !== conv.id);
                saveHistory(updated);
                renderHistoryUI();
            });

            btn.appendChild(titleSpan);
            btn.appendChild(deleteBtn);

            btn.addEventListener("click", function () {
                cargarConversacion(conv);
                cerrarSidebarMovil();
            });

            historyList.appendChild(btn);
        });
    }

    function guardarConversacionActual() {
        if (currentConversation.length === 0) return;
        const history = loadHistory();
        const primeraPregunta = currentConversation.find(m => m.rol === "user")?.texto || "Consulta";
        const title = primeraPregunta.slice(0, 36) + (primeraPregunta.length > 36 ? "..." : "");

        const convIndex = history.findIndex(c => c.id === currentConversationId);
        if (convIndex >= 0) {
            history[convIndex].messages = currentConversation;
            history[convIndex].updatedAt = new Date().toISOString();
        } else {
            currentConversationId = "conv-" + Date.now();
            history.unshift({
                id: currentConversationId,
                title: title,
                createdAt: new Date().toISOString(),
                messages: currentConversation
            });
        }

        saveHistory(history.slice(0, 20)); // Guardar hasta 20 chats
        renderHistoryUI();
    }

    function cargarConversacion(conv) {
        chat.querySelectorAll(".gz-msg").forEach(n => n.remove());
        chat.classList.add("chatting");
        if (welcome) welcome.style.display = "none";

        currentConversationId = conv.id;
        currentConversation = conv.messages || [];

        currentConversation.forEach(m => {
            crearMensaje(m.rol, m.texto, m.fecha, false);
        });

        chat.scrollTop = chat.scrollHeight;
    }

    /* ═══════════════════════════════════════════════════
       INTERFAZ, SIDEBAR Y ANIMACIONES
       ═══════════════════════════════════════════════════ */
    function toggleSidebar() {
        if (!sidebar) return;
        const abierto = sidebar.classList.contains("open");
        sidebar.classList.toggle("open", !abierto);
        if (overlay) overlay.classList.toggle("hidden", abierto);
    }

    function cerrarSidebarMovil() {
        if (sidebar) sidebar.classList.remove("open");
        if (overlay) overlay.classList.add("hidden");
    }

    function replayAnimaciones() {
        const nodos = document.querySelectorAll(".anim-title, .anim-godzilla-wrap, .anim-shockwave, .anim-msg-box, .anim-chips");
        nodos.forEach(function (el) {
            el.style.animation = "none";
            void el.offsetHeight;
            el.style.animation = "";
        });
        runTypewriter();
    }

    function runTypewriter() {
        clearTimeout(typewriterTimeout);
        if (!typewriterEl || !cursorEl) return;
        typewriterEl.innerHTML = "";
        cursorEl.classList.remove("finished");

        const prefixChars = Array.from(phrasePrefix);
        const highlightChars = Array.from(phraseHighlight);
        const suffixChars = Array.from(phraseSuffix);
        const allChars = prefixChars.concat(highlightChars, suffixChars);
        const prefixLen = prefixChars.length;
        const highlightEnd = prefixLen + highlightChars.length;
        const totalLen = allChars.length;
        let charIndex = 0;

        function step() {
            if (charIndex <= totalLen) {
                const visibleChars = allChars.slice(0, charIndex);
                if (charIndex <= prefixLen) {
                    typewriterEl.textContent = visibleChars.join("");
                } else if (charIndex <= highlightEnd) {
                    const pre = allChars.slice(0, prefixLen).join("");
                    const hl = allChars.slice(prefixLen, charIndex).join("");
                    typewriterEl.innerHTML = pre + '<span class="' + highlightClass + '">' + hl + "</span>";
                } else {
                    const pre = allChars.slice(0, prefixLen).join("");
                    const hl = highlightChars.join("");
                    const suf = allChars.slice(highlightEnd, charIndex).join("");
                    typewriterEl.innerHTML = pre + '<span class="' + highlightClass + '">' + hl + "</span>" + suf;
                }
                charIndex += 1;
                const delay = charIndex > prefixLen && charIndex <= highlightEnd ? 65 : 45;
                typewriterTimeout = setTimeout(step, delay);
            } else {
                typewriterEl.innerHTML = phrasePrefix + '<span class="' + highlightClass + '">' + phraseHighlight + "</span>" + phraseSuffix;
                setTimeout(function () {
                    cursorEl.classList.add("finished");
                }, 1400);
            }
        }
        step();
    }

    function crearMensaje(rol, texto, fechaString, guardar = true) {
        const wrap = document.createElement("article");
        wrap.className = "gz-msg" + (rol === "user" ? " user" : "");

        const avatar = document.createElement("div");
        avatar.className = "gz-avatar";
        avatar.innerHTML = rol === "user" ? icono("user") : icono("godzila");

        const bubble = document.createElement("div");
        bubble.className = "gz-bubble";

        const whoRow = document.createElement("div");
        whoRow.className = "flex items-center justify-between mb-1";

        const who = document.createElement("div");
        who.className = "who";
        who.textContent = rol === "user" ? "Tú" : "Godzila";

        const timeSpan = document.createElement("span");
        timeSpan.className = "text-[10px] text-slate-400 font-medium";
        const now = new Date();
        const fechaHora = fechaString || (now.toLocaleDateString('es-PE', { day: '2-digit', month: 'short' }) + " " + now.toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' }));
        timeSpan.textContent = fechaHora;

        whoRow.appendChild(who);
        whoRow.appendChild(timeSpan);

        const body = document.createElement("div");
        body.className = "text";
        body.textContent = texto;

        if (rol === "user") {
            wrap.appendChild(bubble);
            wrap.appendChild(avatar);
        } else {
            wrap.appendChild(avatar);
            wrap.appendChild(bubble);
        }

        bubble.appendChild(whoRow);
        bubble.appendChild(body);

        if (rol === "assistant") {
            const actions = document.createElement("div");
            actions.className = "gz-actions";

            const copyBtn = document.createElement("button");
            copyBtn.type = "button";
            copyBtn.className = "gz-icon-btn";
            copyBtn.title = "Copiar respuesta";
            copyBtn.innerHTML = icono("copy");
            copyBtn.addEventListener("click", function () {
                navigator.clipboard.writeText(texto);
            });

            const speakBtn = document.createElement("button");
            speakBtn.type = "button";
            speakBtn.className = "gz-icon-btn";
            speakBtn.title = "Leer en voz alta";
            speakBtn.innerHTML = icono("speak");
            speakBtn.addEventListener("click", function () {
                if (!window.speechSynthesis) return;
                if (hablando) {
                    window.speechSynthesis.cancel();
                    hablando = false;
                    speakBtn.classList.remove("active");
                    speakBtn.innerHTML = icono("speak");
                    return;
                }
                const utterance = new SpeechSynthesisUtterance(texto);
                utterance.lang = "es-PE";
                utterance.onend = function () {
                    hablando = false;
                    speakBtn.classList.remove("active");
                    speakBtn.innerHTML = icono("speak");
                };
                hablando = true;
                speakBtn.classList.add("active");
                speakBtn.innerHTML = icono("stop");
                window.speechSynthesis.cancel();
                window.speechSynthesis.speak(utterance);
            });

            actions.appendChild(copyBtn);
            actions.appendChild(speakBtn);
            bubble.appendChild(actions);
        }

        chat.appendChild(wrap);
        chat.scrollTop = chat.scrollHeight;

        if (guardar) {
            currentConversation.push({ rol, texto, fecha: fechaHora });
            guardarConversacionActual();
        }
    }

    /* ═══════════════════════════════════════════════════
       ENVÍO DE PREGUNTAS E INGESTA DE MÚLTIPLES ARCHIVOS
       ═══════════════════════════════════════════════════ */
    async function enviar() {
        const pregunta = input.value.trim();
        const archivos = [...selectedFiles];

        if (!pregunta && archivos.length === 0) return;

        if (welcome) welcome.style.display = "none";
        chat.classList.add("chatting");

        // Limpiar input y adjuntos de inmediato
        selectedFiles = [];
        renderAttachedFiles();
        input.value = "";
        autoResize(input);

        // 1. Si hay archivos adjuntos, procesar e ingerir cada uno en InsForge
        if (archivos.length > 0) {
            for (const file of archivos) {
                const indicadorId = "gz-ingest-" + Math.random().toString(36).slice(2);
                const loadingWrap = document.createElement("article");
                loadingWrap.className = "gz-msg";
                loadingWrap.id = indicadorId;
                loadingWrap.innerHTML = `
                    <div class="gz-avatar">${icono("godzila")}</div>
                    <div class="gz-bubble flex items-center gap-2 text-slate-600 text-xs">
                        <span class="w-2 h-2 rounded-full bg-emerald-500 animate-ping"></span>
                        <span>Extrayendo e indexando con Gemini <code>${file.name}</code>...</span>
                    </div>
                `;
                chat.appendChild(loadingWrap);
                chat.scrollTop = chat.scrollHeight;

                try {
                    const extractedText = await extractTextFromFile(file);

                    if (!extractedText || extractedText.trim().length < 10) {
                        throw new Error("No se pudo extraer texto legible del archivo.");
                    }

                    const response = await fetch("https://r262uvrn.us-east.insforge.app/functions/v1/ingest", {
                        method: "POST",
                        headers: { "Content-Type": "application/json" },
                        body: JSON.stringify({
                            source: file.name,
                            text: extractedText
                        })
                    });

                    const indEl = document.getElementById(indicadorId);
                    if (indEl) indEl.remove();

                    if (response.ok) {
                        const data = await response.json();
                        crearMensaje(
                            "assistant",
                            `✔ Archivo indexado con éxito: «${file.name}»\nSe generaron ${data.chunks_count || 1} fragmentos y embeddings en la base de datos de InsForge. Ahora puedes consultarme sobre su contenido.`
                        );
                    } else {
                        const errData = await response.json().catch(() => ({}));
                        crearMensaje(
                            "assistant",
                            `⚠️ No se pudo indexar «${file.name}»: ${errData.error || errData.detail || "Error en el servidor de InsForge."}`
                        );
                    }
                } catch (err) {
                    const indEl = document.getElementById(indicadorId);
                    if (indEl) indEl.remove();
                    crearMensaje(
                        "assistant",
                        `⚠️ Error al procesar «${file.name}»: ${err.message || err}`
                    );
                }
            }
        }

        // 2. Si además se escribió una pregunta, consultar con RAG al endpoint 'ask'
        if (pregunta) {
            crearMensaje("user", pregunta);

            const indicadorId = "gz-loading-" + Date.now();
            const loadingWrap = document.createElement("article");
            loadingWrap.className = "gz-msg";
            loadingWrap.id = indicadorId;
            loadingWrap.innerHTML = `
                <div class="gz-avatar">${icono("godzila")}</div>
                <div class="gz-bubble flex items-center gap-2 text-slate-500 text-sm">
                    <span class="w-2 h-2 rounded-full bg-emerald-500 animate-ping"></span>
                    <span>Godzila está consultando el catálogo y documentos...</span>
                </div>
            `;
            chat.appendChild(loadingWrap);
            chat.scrollTop = chat.scrollHeight;

            try {
                const response = await fetch("https://r262uvrn.us-east.insforge.app/functions/v1/ask", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ question: pregunta })
                });

                const indEl = document.getElementById(indicadorId);
                if (indEl) indEl.remove();

                if (response.ok) {
                    const data = await response.json();
                    let respuestaFinal = data.answer || "No obtuve una respuesta válida.";

                    if (data.sources && Array.isArray(data.sources) && data.sources.length > 0) {
                        respuestaFinal += "\n\n📚 Fuentes consultadas:\n" + data.sources.map(s => `• ${s}`).join("\n");
                    }

                    crearMensaje("assistant", respuestaFinal);
                } else {
                    const errorData = await response.json().catch(() => ({}));
                    const mensajeError = errorData.error || errorData.detail || "Error en el servicio RAG.";
                    crearMensaje(
                        "assistant",
                        `⚠️ Hubo un inconveniente al consultar a Godzila AI: ${mensajeError}`
                    );
                }
            } catch (error) {
                const indEl = document.getElementById(indicadorId);
                if (indEl) indEl.remove();

                crearMensaje(
                    "assistant",
                    "⚠️ No se pudo conectar con la infraestructura de InsForge. Verifica tu conexión o el estado de la función 'ask'."
                );
            }
        }

        chat.scrollTop = chat.scrollHeight;
    }

    /* ═══════════════════════════════════════════════════
       RECONOCIMIENTO DE VOZ Y EVENTOS
       ═══════════════════════════════════════════════════ */
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (SpeechRecognition) {
        reconocimiento = new SpeechRecognition();
        reconocimiento.lang = "es-PE";
        reconocimiento.interimResults = false;
        reconocimiento.onresult = function (evento) {
            const dicho = evento.results[0][0].transcript;
            input.value = (input.value ? input.value + " " : "") + dicho;
            autoResize(input);
        };
        reconocimiento.onend = function () {
            micBtn.classList.remove("text-rose-500", "animate-pulse");
        };
    }

    function toggleMic() {
        if (!reconocimiento) {
            micBtn.title = "El micrófono no está disponible en este navegador";
            return;
        }
        if (micBtn.classList.contains("text-rose-500")) {
            reconocimiento.stop();
            micBtn.classList.remove("text-rose-500", "animate-pulse");
            return;
        }
        micBtn.classList.add("text-rose-500", "animate-pulse");
        reconocimiento.start();
    }

    form.addEventListener("submit", function (evento) {
        evento.preventDefault();
        enviar();
    });

    input.addEventListener("input", function () {
        autoResize(input);
    });

    input.addEventListener("keydown", function (evento) {
        if (evento.key === "Enter" && !evento.shiftKey) {
            evento.preventDefault();
            if (!sendBtn.disabled) {
                enviar();
            }
        }
    });

    fileInput.addEventListener("change", handleFileSelect);

    document.querySelectorAll(".gz-chip").forEach(function (chip) {
        chip.addEventListener("click", function () {
            fillPrompt(chip.getAttribute("data-q") || chip.textContent.trim());
        });
    });

    micBtn.addEventListener("click", toggleMic);
    if (collapseBtn) collapseBtn.addEventListener("click", toggleSidebar);
    if (mainToggle) mainToggle.addEventListener("click", toggleSidebar);
    if (overlay) overlay.addEventListener("click", cerrarSidebarMovil);

    if (newChatBtn) {
        newChatBtn.addEventListener("click", function () {
            chat.querySelectorAll(".gz-msg").forEach(nodo => nodo.remove());
            chat.classList.remove("chatting");
            if (welcome) welcome.style.display = "";
            selectedFiles = [];
            renderAttachedFiles();
            input.value = "";
            currentConversation = [];
            currentConversationId = null;
            autoResize(input);
            cerrarSidebarMovil();
            replayAnimaciones();
            input.focus();
        });
    }

    document.getElementById("gzReplay").addEventListener("click", replayAnimaciones);

    window.fillPrompt = fillPrompt;
    window.toggleSidebar = toggleSidebar;
    window.restartAnimation = replayAnimaciones;

    runTypewriter();
    autoResize(input);
    renderHistoryUI();
})();
