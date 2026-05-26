document.addEventListener('DOMContentLoaded', function () {
    const container = document.querySelector('.testimonios-container');
    const prevBtn = document.querySelector('.testimonio-prev');
    const nextBtn = document.querySelector('.testimonio-next');
    const indicators = document.querySelectorAll('.indicator');

    if (!container) return;

    let currentIndex = 0;

    function getCardWidth() {
        const firstCard = container.querySelector('.testimonio-card');
        if (!firstCard) return 0;
        const gap = parseFloat(getComputedStyle(container).gap) || 32;
        return firstCard.getBoundingClientRect().width + gap;
    }

    function getTotalCards() {
        return container.querySelectorAll('.testimonio-card').length;
    }

    function scrollToCard(index) {
        const cardWidth = getCardWidth();
        container.scrollTo({
            left: index * cardWidth,
            behavior: 'smooth'
        });
    }

    function updateIndicators(index) {
        indicators.forEach((indicator, i) => {
            indicator.classList.toggle('bg-[#5C3C76]', i === index);
            indicator.classList.toggle('bg-[#5C3C76]/30', i !== index);
            indicator.classList.toggle('scale-125', i === index);
        });
    }

    function goTo(index) {
        const total = getTotalCards();
        currentIndex = Math.max(0, Math.min(index, total - 1));
        scrollToCard(currentIndex);
        updateIndicators(currentIndex);
        // Actualiza visibilidad de flechas
        prevBtn && (prevBtn.style.opacity = currentIndex === 0 ? '0.3' : '1');
        nextBtn && (nextBtn.style.opacity = currentIndex === total - 1 ? '0.3' : '1');
    }

    // Botones
    prevBtn?.addEventListener('click', () => goTo(currentIndex - 1));
    nextBtn?.addEventListener('click', () => goTo(currentIndex + 1));

    // Indicadores
    indicators.forEach((indicator, index) => {
        indicator.addEventListener('click', () => goTo(index));
    });

    // Detectar scroll manual (swipe o scroll del usuario)
    let scrollTimeout;
    container.addEventListener('scroll', () => {
        clearTimeout(scrollTimeout);
        scrollTimeout = setTimeout(() => {
            const cardWidth = getCardWidth();
            if (cardWidth > 0) {
                const newIndex = Math.round(container.scrollLeft / cardWidth);
                if (newIndex !== currentIndex) {
                    currentIndex = newIndex;
                    updateIndicators(currentIndex);
                    prevBtn && (prevBtn.style.opacity = currentIndex === 0 ? '0.3' : '1');
                    nextBtn && (nextBtn.style.opacity = currentIndex === getTotalCards() - 1 ? '0.3' : '1');
                }
            }
        }, 100);
    });

    // Swipe táctil
    let touchStartX = 0;
    container.addEventListener('touchstart', e => {
        touchStartX = e.touches[0].clientX;
    }, { passive: true });

    container.addEventListener('touchend', e => {
        const diff = touchStartX - e.changedTouches[0].clientX;
        if (Math.abs(diff) > 50) {
            goTo(diff > 0 ? currentIndex + 1 : currentIndex - 1);
        }
    }, { passive: true });

    // Responsive
    let resizeTimeout;
    window.addEventListener('resize', () => {
        clearTimeout(resizeTimeout);
        resizeTimeout = setTimeout(() => goTo(currentIndex), 250);
    });

    // Inicializar
    setTimeout(() => goTo(0), 150);
});