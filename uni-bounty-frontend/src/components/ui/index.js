// UI Component Library - Maximalism Style
// Export all components for easy importing

export { default as MaxButton } from './MaxButton.vue'
export { default as MaxCard } from './MaxCard.vue'
export { default as MaxInput } from './MaxInput.vue'
export { default as MaxPopup } from './MaxPopup.vue'
export { default as MaxToast } from './MaxToast.vue'
export { default as MaxTabs } from './MaxTabs.vue'
export { default as MaxList } from './MaxList.vue'
export { default as MaxBadge } from './MaxBadge.vue'
export { default as MaxAvatar } from './MaxAvatar.vue'
export { default as MaxHeader } from './MaxHeader.vue'

// Floating Decorations Component
export { default as FloatingDecorations } from './FloatingDecorations.vue'

// Toast utility function - Creates toast on the fly
import { ref, nextTick } from 'vue'

let toastContainer = null
let toastInstance = null
let hideTimer = null

function ensureContainer() {
    if (!toastContainer) {
        toastContainer = document.createElement('div')
        toastContainer.id = 'max-toast-container'
        toastContainer.style.cssText = `
            position: fixed;
            top: 0;
            left: 0;
            right: 0;
            bottom: 0;
            pointer-events: none;
            z-index: 9999;
        `
        document.body.appendChild(toastContainer)
    }
    return toastContainer
}

export function showMaxToast(options = {}) {
    if (typeof options === 'string') {
        options = { message: options }
    }

    const { message, type = 'info', duration = 2000, position = 'top' } = options

    // Clear existing timer
    if (hideTimer) {
        clearTimeout(hideTimer)
        hideTimer = null
    }

    const container = ensureContainer()

    // Type to icon mapping
    const icons = {
        success: '✅',
        error: '❌',
        warning: '⚠️',
        info: '💡',
        loading: '⏳'
    }

    // Type to color mapping (border and icon color)
    const colors = {
        success: '#00F5D4',
        error: '#FF3AF2',
        warning: '#FFE600',
        info: '#7B2FFF',
        loading: '#FF6B35'
    }

    // Position styles
    const positionStyles = {
        top: 'top: calc(env(safe-area-inset-top, 0px) + 20px);',
        center: 'top: 50%; transform: translate(-50%, -50%);',
        bottom: 'bottom: calc(env(safe-area-inset-bottom, 0px) + 100px);'
    }

    const color = colors[type] || colors.info
    const icon = icons[type] || icons.info
    const posStyle = positionStyles[position] || positionStyles.top

    // Create or update toast HTML
    container.innerHTML = `
        <div class="max-toast-item" style="
            position: fixed;
            left: 50%;
            ${position !== 'center' ? 'transform: translateX(-50%);' : ''}
            ${posStyle}
            display: flex;
            align-items: center;
            gap: 8px;
            padding: 12px 20px;
            background: rgba(45, 27, 78, 0.95);
            backdrop-filter: blur(20px);
            border: 4px solid ${color};
            border-radius: 9999px;
            font-family: 'Outfit', sans-serif;
            font-weight: 700;
            font-size: 14px;
            text-transform: uppercase;
            letter-spacing: 0.05em;
            white-space: nowrap;
            box-shadow: 4px 4px 0 #FFE600, 8px 8px 0 #00F5D4,
                        0 0 20px rgba(255, 58, 242, 0.5), 0 0 40px rgba(0, 245, 212, 0.3);
            animation: toastSlideIn 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
            pointer-events: auto;
        ">
            <span style="font-size: 18px; ${type === 'loading' ? 'animation: toastSpin 1s linear infinite;' : ''}">${icon}</span>
            <span style="color: #FFFFFF;">${message}</span>
        </div>
        <style>
            @keyframes toastSlideIn {
                from { opacity: 0; transform: translateX(-50%) translateY(-20px) scale(0.9); }
                to { opacity: 1; transform: translateX(-50%) translateY(0) scale(1); }
            }
            @keyframes toastSlideOut {
                from { opacity: 1; transform: translateX(-50%) translateY(0) scale(1); }
                to { opacity: 0; transform: translateX(-50%) translateY(-10px) scale(0.95); }
            }
            @keyframes toastSpin {
                from { transform: rotate(0deg); }
                to { transform: rotate(360deg); }
            }
        </style>
    `

    // Auto hide (except for loading type with duration 0)
    if (duration > 0 && type !== 'loading') {
        hideTimer = setTimeout(() => {
            const toast = container.querySelector('.max-toast-item')
            if (toast) {
                toast.style.animation = 'toastSlideOut 0.2s ease forwards'
                setTimeout(() => {
                    container.innerHTML = ''
                }, 200)
            }
        }, duration)
    }
}

// Confirm dialog utility
export function showMaxConfirm(options = {}) {
    return new Promise((resolve) => {
        const { title = '确认', message = '', confirmText = '确定', cancelText = '取消' } = options

        // Create modal overlay
        const overlay = document.createElement('div')
        overlay.style.cssText = `
            position: fixed;
            top: 0;
            left: 0;
            right: 0;
            bottom: 0;
            background: rgba(13, 13, 26, 0.8);
            backdrop-filter: blur(10px);
            display: flex;
            align-items: center;
            justify-content: center;
            z-index: 10000;
            animation: fadeIn 0.2s ease;
        `

        overlay.innerHTML = `
            <div style="
                background: rgba(45, 27, 78, 0.95);
                border: 4px solid #FF3AF2;
                border-radius: 24px;
                padding: 24px;
                max-width: 320px;
                width: 90%;
                box-shadow: 8px 8px 0 #FFE600, 16px 16px 0 #00F5D4;
                animation: scaleIn 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
            ">
                <h3 style="
                    font-family: 'Outfit', sans-serif;
                    font-size: 20px;
                    font-weight: 800;
                    color: #FFFFFF;
                    text-transform: uppercase;
                    margin: 0 0 12px;
                    text-shadow: 2px 2px 0px #7B2FFF;
                ">${title}</h3>
                <p style="
                    color: rgba(255, 255, 255, 0.8);
                    font-size: 14px;
                    line-height: 1.6;
                    margin: 0 0 24px;
                ">${message}</p>
                <div style="display: flex; gap: 12px;">
                    <button id="confirm-cancel" style="
                        flex: 1;
                        padding: 12px;
                        background: transparent;
                        border: 3px dashed #00F5D4;
                        border-radius: 12px;
                        font-family: 'Outfit', sans-serif;
                        font-weight: 700;
                        font-size: 14px;
                        text-transform: uppercase;
                        color: #00F5D4;
                        cursor: pointer;
                    ">${cancelText}</button>
                    <button id="confirm-ok" style="
                        flex: 1;
                        padding: 12px;
                        background: linear-gradient(135deg, #FF3AF2, #7B2FFF, #00F5D4);
                        background-size: 200% auto;
                        border: 3px solid #FFE600;
                        border-radius: 12px;
                        font-family: 'Outfit', sans-serif;
                        font-weight: 700;
                        font-size: 14px;
                        text-transform: uppercase;
                        color: #FFFFFF;
                        cursor: pointer;
                        box-shadow: 0 0 20px rgba(255, 58, 242, 0.5);
                    ">${confirmText}</button>
                </div>
            </div>
            <style>
                @keyframes fadeIn { from { opacity: 0; } to { opacity: 1; } }
                @keyframes scaleIn { from { opacity: 0; transform: scale(0.9); } to { opacity: 1; transform: scale(1); } }
            </style>
        `

        document.body.appendChild(overlay)

        const cleanup = (result) => {
            overlay.style.animation = 'fadeIn 0.2s ease reverse'
            setTimeout(() => {
                document.body.removeChild(overlay)
                resolve(result)
            }, 200)
        }

        overlay.querySelector('#confirm-ok').addEventListener('click', () => cleanup(true))
        overlay.querySelector('#confirm-cancel').addEventListener('click', () => cleanup(false))
        overlay.addEventListener('click', (e) => {
            if (e.target === overlay) cleanup(false)
        })
    })
}
