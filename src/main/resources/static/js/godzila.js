(function () {
    const chat = document.getElementById("gzThread");
    const welcome = document.getElementById("gzWelcome");
    const form = document.getElementById("gzForm");
    const input = document.getElementById("gzInput");
    const sendBtn = document.getElementById("gzSend");
    const fileInput = document.getElementById("gzPdf");
    const attachRow = document.getElementById("gzAttachRow");
    const attachedFileName = document.getElementById("attachedFileName");
    const micBtn = document.getElementById("gzMic");
    const sidebar = document.getElementById("gzSidebar");
    const overlay = document.getElementById("gzOverlay");
    const newChatBtn = document.getElementById("gzNewChat");
    const collapseBtn = document.getElementById("gzSidebarCollapseBtn");
    const mainToggle = document.getElementById("gzMainToggle");
    const typewriterEl = document.getElementById("typewriterText");
    const cursorEl = document.getElementById("typewriterCursor");

    let adjunto = null;
    let hablando = false;
    let reconocimiento = null;
    let typewriterTimeout;

    const phrasePrefix = "Hola, me llamo ";
    const phraseHighlight = "Godzila";
    const phraseSuffix = " 🦖";
    const highlightClass = "bg-gradient-to-r from-emerald-600 via-teal-500 to-lime-600 bg-clip-text text-transparent";

    function icono(nombre) {
        const icons = {
            copy: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>',
            speak: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14M15.54 8.46a5 5 0 0 1 0 7.07"/></svg>',
            stop: '<svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="6" width="12" height="12" rx="2"/></svg>',
            godzila: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none"><path d="M4 18c2-6 5-10 8-11 1 3 2 5 4 6-3 1-5 3-6 7H4z" fill="#059669"/><path d="M13 7c1.5-2 3-3 5-3 .2 2-.2 4-1.5 5.5C15 10 14 9 13 7z" fill="#84cc16"/></svg>',
            user: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="8" r="4"/><path d="M4 20c1.5-4 5-6 8-6s6.5 2 8 6"/></svg>'
        };
        return icons[nombre] || "";
    }

    function actualizarEnvio() {
        sendBtn.disabled = !input.value.trim() && !adjunto;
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

    function mostrarAdjunto() {
        if (!adjunto) {
            attachRow.classList.add("hidden");
            attachRow.classList.remove("flex");
            return;
        }
        attachedFileName.textContent = adjunto.name;
        attachRow.classList.remove("hidden");
        attachRow.classList.add("flex");
    }

    function handleFileSelect(evento) {
        const archivo = evento.target.files && evento.target.files[0];
        if (!archivo) {
            return;
        }
        adjunto = archivo;
        mostrarAdjunto();
        actualizarEnvio();
    }

    function removeAttachment() {
        adjunto = null;
        fileInput.value = "";
        mostrarAdjunto();
        actualizarEnvio();
    }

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
        if (!typewriterEl || !cursorEl) {
            return;
        }
        typewriterEl.innerHTML = "";
        cursorEl.classList.remove("finished");

        // Use Array.from so multi-byte emoji are treated as single characters
        var prefixChars = Array.from(phrasePrefix);
        var highlightChars = Array.from(phraseHighlight);
        var suffixChars = Array.from(phraseSuffix);
        var allChars = prefixChars.concat(highlightChars, suffixChars);
        var prefixLen = prefixChars.length;
        var highlightEnd = prefixLen + highlightChars.length;
        var totalLen = allChars.length;
        var charIndex = 0;

        function step() {
            if (charIndex <= totalLen) {
                var visibleChars = allChars.slice(0, charIndex);
                if (charIndex <= prefixLen) {
                    typewriterEl.textContent = visibleChars.join("");
                } else if (charIndex <= highlightEnd) {
                    var pre = allChars.slice(0, prefixLen).join("");
                    var hl = allChars.slice(prefixLen, charIndex).join("");
                    typewriterEl.innerHTML = pre + '<span class="' + highlightClass + '">' + hl + "</span>";
                } else {
                    var pre = allChars.slice(0, prefixLen).join("");
                    var hl = highlightChars.join("");
                    var suf = allChars.slice(highlightEnd, charIndex).join("");
                    typewriterEl.innerHTML = pre + '<span class="' + highlightClass + '">' + hl + "</span>" + suf;
                }
                charIndex += 1;
                var delay = charIndex > prefixLen && charIndex <= highlightEnd ? 65 : 45;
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

    function crearMensaje(rol, texto) {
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
        timeSpan.textContent = now.toLocaleDateString('es-PE', { day: '2-digit', month: 'short' }) + " " + now.toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' });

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
                if (!window.speechSynthesis) {
                    return;
                }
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
    }

    function enviar() {
        const pregunta = input.value.trim();
        if (!pregunta && !adjunto) {
            return;
        }

        if (welcome) {
            welcome.style.display = "none";
        }
        chat.classList.add("chatting");

        let contenido = pregunta;
        if (adjunto) {
            contenido = (pregunta ? pregunta + "\n\n" : "") + "Archivo adjunto: " + adjunto.name;
        }

        crearMensaje("user", contenido);
        crearMensaje(
            "assistant",
            "Recibí tu consulta. Cuando conectes Infoge y RAG, Godzila responderá con datos reales del inventario, movimientos y métricas de la librería."
        );

        removeAttachment();
        input.value = "";
        autoResize(input);
        chat.scrollTop = chat.scrollHeight;
    }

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
    document.getElementById("gzRemoveFile").addEventListener("click", removeAttachment);

    document.querySelectorAll(".gz-chip").forEach(function (chip) {
        chip.addEventListener("click", function () {
            fillPrompt(chip.getAttribute("data-q") || chip.textContent.trim());
        });
    });

    micBtn.addEventListener("click", toggleMic);
    if (collapseBtn) {
        collapseBtn.addEventListener("click", toggleSidebar);
    }
    if (mainToggle) {
        mainToggle.addEventListener("click", toggleSidebar);
    }
    if (overlay) {
        overlay.addEventListener("click", cerrarSidebarMovil);
    }

    if (newChatBtn) {
        newChatBtn.addEventListener("click", function () {
            chat.querySelectorAll(".gz-msg").forEach(function (nodo) {
                nodo.remove();
            });
            chat.classList.remove("chatting");
            if (welcome) {
                welcome.style.display = "";
            }
            removeAttachment();
            input.value = "";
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
    window.handleFileSelect = handleFileSelect;
    window.removeAttachment = removeAttachment;
    window.toggleMic = toggleMic;
    window.autoResize = autoResize;

    runTypewriter();
    autoResize(input);
})();
