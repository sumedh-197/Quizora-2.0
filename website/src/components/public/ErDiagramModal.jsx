import React, { useCallback, useEffect, useRef } from 'react';
import { ZoomIn, ZoomOut, RotateCcw, X } from 'lucide-react';

export default function ErDiagramModal({ isOpen, onClose, imageSrc, imageAlt }) {
  const stageRef = useRef(null);
  const imgRef = useRef(null);
  const closeBtnRef = useRef(null);
  const transformRef = useRef({ s: 1, x: 0, y: 0, fit: 1 });
  const pointersRef = useRef(new Map());
  const pinchDistRef = useRef(null);

  const applyTransform = useCallback(() => {
    const img = imgRef.current;
    if (!img) return;
    const { s, x, y } = transformRef.current;
    img.style.transform = `translate3d(${x}px, ${y}px, 0) scale(${s})`;
  }, []);

  const resetView = useCallback(() => {
    const stage = stageRef.current;
    const img = imgRef.current;
    if (!stage || !img) return;
    const W = stage.clientWidth;
    const H = stage.clientHeight;
    const w = img.naturalWidth || W;
    const h = img.naturalHeight || H;
    if (!W || !H) return;
    const fit = Math.min(W / w, H / h);
    transformRef.current = {
      fit,
      s: fit,
      x: (W - w * fit) / 2,
      y: (H - h * fit) / 2,
    };
    applyTransform();
  }, [applyTransform]);

  const zoomAt = useCallback(
    (factor, cx, cy) => {
      const stage = stageRef.current;
      if (!stage) return;
      const cur = transformRef.current;
      const nextScale = Math.min(Math.max(cur.s * factor, cur.fit * 0.5), cur.fit * 12);
      const ratio = nextScale / cur.s;
      const px = cx ?? stage.clientWidth / 2;
      const py = cy ?? stage.clientHeight / 2;
      transformRef.current = {
        ...cur,
        s: nextScale,
        x: px - (px - cur.x) * ratio,
        y: py - (py - cur.y) * ratio,
      };
      applyTransform();
    },
    [applyTransform]
  );

  useEffect(() => {
    if (!isOpen) return undefined;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    const timer = setTimeout(() => {
      closeBtnRef.current?.focus();
      if (imgRef.current?.complete) {
        resetView();
      }
    }, 20);

    const onKeyDown = (e) => {
      if (e.key === 'Escape') onClose();
    };
    const onResize = () => resetView();

    window.addEventListener('keydown', onKeyDown);
    window.addEventListener('resize', onResize);

    return () => {
      clearTimeout(timer);
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', onKeyDown);
      window.removeEventListener('resize', onResize);
    };
  }, [isOpen, onClose, resetView]);

  useEffect(() => {
    const stage = stageRef.current;
    if (!isOpen || !stage) return undefined;

    const onWheel = (e) => {
      e.preventDefault();
      const rect = stage.getBoundingClientRect();
      zoomAt(e.deltaY < 0 ? 1.16 : 1 / 1.16, e.clientX - rect.left, e.clientY - rect.top);
    };

    stage.addEventListener('wheel', onWheel, { passive: false });
    return () => stage.removeEventListener('wheel', onWheel);
  }, [isOpen, zoomAt]);

  if (!isOpen) return null;

  const getPinchDistance = () => {
    const pts = [...pointersRef.current.values()];
    if (pts.length < 2) return null;
    return Math.hypot(pts[0][0] - pts[1][0], pts[0][1] - pts[1][1]);
  };

  const handlePointerDown = (e) => {
    const stage = stageRef.current;
    if (!stage) return;
    stage.setPointerCapture(e.pointerId);
    pointersRef.current.set(e.pointerId, [e.clientX, e.clientY]);
    pinchDistRef.current = pointersRef.current.size === 2 ? getPinchDistance() : null;
  };

  const handlePointerMove = (e) => {
    const prev = pointersRef.current.get(e.pointerId);
    if (!prev) return;
    pointersRef.current.set(e.pointerId, [e.clientX, e.clientY]);

    if (pointersRef.current.size === 2) {
      const nextDist = getPinchDistance();
      const stage = stageRef.current;
      const pts = [...pointersRef.current.values()];
      if (pinchDistRef.current && nextDist && stage) {
        const rect = stage.getBoundingClientRect();
        zoomAt(
          nextDist / pinchDistRef.current,
          (pts[0][0] + pts[1][0]) / 2 - rect.left,
          (pts[0][1] + pts[1][1]) / 2 - rect.top
        );
      }
      pinchDistRef.current = nextDist;
    } else {
      transformRef.current.x += e.clientX - prev[0];
      transformRef.current.y += e.clientY - prev[1];
      applyTransform();
    }
  };

  const handlePointerUp = (e) => {
    pointersRef.current.delete(e.pointerId);
    pinchDistRef.current = null;
  };

  const handleDoubleClick = (e) => {
    const stage = stageRef.current;
    if (!stage) return;
    const rect = stage.getBoundingClientRect();
    zoomAt(1.8, e.clientX - rect.left, e.clientY - rect.top);
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-slate-950/95 flex flex-col select-none"
      role="dialog"
      aria-modal="true"
      aria-label="ER diagram full-screen viewer"
    >
      <div className="flex items-center justify-between px-4 py-3 border-b border-slate-800 text-white shrink-0">
        <div>
          <span className="text-sm font-bold">Entity Relationship Diagram</span>
          <span className="hidden sm:inline text-xs text-slate-400 ml-3">
            Drag to pan · Scroll or double-click to zoom
          </span>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => zoomAt(1 / 1.3)}
            aria-label="Zoom out"
            className="w-9 h-9 rounded-lg bg-slate-800 hover:bg-slate-700 border border-slate-700 flex items-center justify-center transition-colors"
          >
            <ZoomOut className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={resetView}
            aria-label="Reset zoom"
            className="px-3 h-9 rounded-lg bg-slate-800 hover:bg-slate-700 border border-slate-700 text-xs font-bold flex items-center gap-1.5 transition-colors"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span>1:1 Fit</span>
          </button>
          <button
            type="button"
            onClick={() => zoomAt(1.3)}
            aria-label="Zoom in"
            className="w-9 h-9 rounded-lg bg-slate-800 hover:bg-slate-700 border border-slate-700 flex items-center justify-center transition-colors"
          >
            <ZoomIn className="w-4 h-4" />
          </button>
          <button
            ref={closeBtnRef}
            type="button"
            onClick={onClose}
            aria-label="Close viewer"
            className="w-9 h-9 rounded-lg bg-rose-600/90 hover:bg-rose-600 border border-rose-500 flex items-center justify-center transition-colors ml-1"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      </div>

      <div
        ref={stageRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        onDoubleClick={handleDoubleClick}
        className="flex-1 overflow-hidden touch-none cursor-grab active:cursor-grabbing relative"
      >
        <img
          ref={imgRef}
          src={imageSrc}
          alt={imageAlt}
          onLoad={resetView}
          draggable={false}
          className="absolute top-0 left-0 origin-top-left max-w-none select-none bg-white rounded-sm shadow-2xl"
        />
      </div>
    </div>
  );
}
