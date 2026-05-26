// @ts-nocheck
/* global gsap, ScrollTrigger */
gsap.registerPlugin(ScrollTrigger);

// ============================
// ANIMACIONES PRINCIPALES - CORREGIDAS
// ============================

// 1. TÍTULOS - Slide up con glow (FUNCIONANDO)
const titles = ["#edifica-title p", "#nodus-title p", "#speakers-title p"];
titles.forEach((title, index) => {
    gsap.fromTo(title,
        { opacity: 0, y: 80, scale: 0.8 },
        {
            opacity: 1,
            y: 0,
            scale: 1,
            duration: 1.2,
            ease: "back.out(1.7)",
            scrollTrigger: {
                trigger: title,
                start: "top 85%",
                toggleActions: "play none none reverse"
            }
        }
    );
});

// 2. ANIMACIÓN EDIFICA - CORREGIDA ✅ (AHORA SÍ APARECEN LOS ICONOS)
gsap.timeline({
    scrollTrigger: {
        trigger: "#edifica-section",
        start: "top 85%",
        toggleActions: "play none none reverse"
    }
})
    .to("#edifica-desc", { opacity: 1, x: 0, duration: 1, ease: "power3.out" }, 0)
    .to("#edifica-btn", { opacity: 1, scale: 1, duration: 0.8, ease: "back.out(1.7)" }, "-=0.3")
    // ✅ ICONS EDIFICA - Selector específico por IDs
    .to(["#icon1", "#icon2", "#icon3", "#icon4", "#icon5", "#icon6"], {
        opacity: 1,
        scale: 1,
        duration: 0.6,
        stagger: 0.12,
        ease: "elastic.out(1, 0.5)"
    }, "-=0.4");

// 3. ANIMACIÓN NODUS (FUNCIONANDO)
gsap.timeline({
    scrollTrigger: {
        trigger: "#nodus-section",
        start: "top 85%",
        toggleActions: "play none none reverse"
    }
})
    .to("#nodus-desc", { opacity: 1, x: 0, duration: 1, ease: "power3.out" }, 0)
    .to("#nodus-btn", { opacity: 1, scale: 1, duration: 0.8, ease: "back.out(1.7)" }, "-=0.3")
    .to(["#nodus-icon1", "#nodus-icon2", "#nodus-icon3"], {
        opacity: 1,
        scale: 1,
        duration: 0.6,
        stagger: 0.15,
        ease: "elastic.out(1, 0.5)"
    }, "-=0.5");

// 4. ANIMACIÓN SPEAKERS (FUNCIONANDO)
gsap.timeline({
    scrollTrigger: {
        trigger: "#speakers-section",
        start: "top 85%",
        toggleActions: "play none none reverse"
    }
})
    .to("#speakers-desc", { opacity: 1, x: 0, duration: 1, ease: "power3.out" }, 0)
    .to("#speakers-btn", { opacity: 1, scale: 1, duration: 0.8, ease: "back.out(1.7)" }, "-=0.3")
    .to(["#speaker-icon1", "#speaker-icon2", "#speaker-icon3"], {
        opacity: 1,
        scale: 1,
        duration: 0.6,
        stagger: 0.12,
        ease: "elastic.out(1, 0.5)"
    }, "-=0.5");

// ============================
// MICRO-INTERACCIONES MEJORADAS
// ============================

// Hover en TODOS los iconos (CORREGIDO)
document.addEventListener('DOMContentLoaded', () => {
    // EDIFICA Icons
    ["#icon1", "#icon2", "#icon3", "#icon4", "#icon5", "#icon6"].forEach(id => {
        const icon = document.querySelector(id);
        if (icon) {
            icon.addEventListener('mouseenter', () => {
                gsap.to(icon, { scale: 1.15, rotate: 5, duration: 0.3, ease: "power2.out" });
                gsap.to(icon.querySelector('img'), { rotate: 15, y: -5, duration: 0.4, ease: "power2.out" });
            });
            icon.addEventListener('mouseleave', () => {
                gsap.to(icon, { scale: 1, rotate: 0, duration: 0.3, ease: "power2.out" });
                gsap.to(icon.querySelector('img'), { rotate: 0, y: 0, duration: 0.4, ease: "power2.out" });
            });
        }
    });

    // NODUS Icons
    ["#nodus-icon1", "#nodus-icon2", "#nodus-icon3"].forEach(id => {
        const icon = document.querySelector(id);
        if (icon) {
            icon.addEventListener('mouseenter', () => {
                gsap.to(icon, { scale: 1.15, rotate: 5, duration: 0.3, ease: "power2.out" });
                gsap.to(icon.querySelector('img'), { rotate: 15, y: -5, duration: 0.4, ease: "power2.out" });
            });
            icon.addEventListener('mouseleave', () => {
                gsap.to(icon, { scale: 1, rotate: 0, duration: 0.3, ease: "power2.out" });
                gsap.to(icon.querySelector('img'), { rotate: 0, y: 0, duration: 0.4, ease: "power2.out" });
            });
        }
    });

    // SPEAKERS Icons
    ["#speaker-icon1", "#speaker-icon2", "#speaker-icon3"].forEach(id => {
        const icon = document.querySelector(id);
        if (icon) {
            icon.addEventListener('mouseenter', () => {
                gsap.to(icon, { scale: 1.15, rotate: 5, duration: 0.3, ease: "power2.out" });
                gsap.to(icon.querySelector('img'), { rotate: 15, y: -5, duration: 0.4, ease: "power2.out" });
            });
            icon.addEventListener('mouseleave', () => {
                gsap.to(icon, { scale: 1, rotate: 0, duration: 0.3, ease: "power2.out" });
                gsap.to(icon.querySelector('img'), { rotate: 0, y: 0, duration: 0.4, ease: "power2.out" });
            });
        }
    });
});

// Botones con sweep animation MEJORADO
document.querySelectorAll('button').forEach(btn => {
    btn.addEventListener('mouseenter', () => {
        gsap.to(btn, {
            scale: 1.05,
            boxShadow: "0 15px 35px rgba(0,0,0,0.3)",
            duration: 0.3,
            ease: "power2.out"
        });
    });
    btn.addEventListener('mouseleave', () => {
        gsap.to(btn, {
            scale: 1,
            boxShadow: "0 10px 25px rgba(0,0,0,0.2)",
            duration: 0.3,
            ease: "power2.out"
        });
    });
});

// ============================
// EFECTOS CONTINUOS
// ============================

// Floating sutil en imágenes de fondo
gsap.to("img[src*='Rectangle_']", {
    y: "12px",
    duration: 4,
    repeat: -1,
    yoyo: true,
    ease: "sine.inOut"
});

// Glow pulsante en títulos (MEJORADO)
gsap.to("p[data-title]", {
    textShadow: "0 0 30px currentColor",
    duration: 2.5,
    repeat: -1,
    yoyo: true,
    ease: "power2.inOut"
});

// Parallax en secciones (MEJORADO)
gsap.utils.toArray("[id$='-section']").forEach((section, i) => {
    gsap.to(section, {
        yPercent: -15 * (i + 1),
        ease: "none",
        scrollTrigger: {
            trigger: section,
            scrub: 1.5,
            start: "top bottom",
            end: "bottom top"
        }
    });
});

// ============================
// DEBUG - Para verificar que todo carga
// ============================
console.log("✅ GSAP Animations Loaded!");
console.log("EDIFICA Icons:", document.querySelectorAll("#icon1, #icon2, #icon3, #icon4, #icon5, #icon6").length);
console.log("NODUS Icons:", document.querySelectorAll("#nodus-icon1, #nodus-icon2, #nodus-icon3").length);
console.log("SPEAKERS Icons:", document.querySelectorAll("#speaker-icon1, #speaker-icon2, #speaker-icon3").length);