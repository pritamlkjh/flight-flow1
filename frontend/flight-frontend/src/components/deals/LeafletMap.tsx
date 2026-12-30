import { useEffect, useRef } from 'react';
import L from 'leaflet';

export interface MapMarker {
  lat: number;
  lng: number;
  label: string;
  sublabel?: string;
  color?: string;
  onClick?: () => void;
}

export interface MapRoute {
  from: [number, number];
  to: [number, number];
  color?: string;
  dashed?: boolean;
}

interface LeafletMapProps {
  markers: MapMarker[];
  routes?: MapRoute[];
  height?: string;
}

const LeafletMap = ({ markers, routes = [], height = '420px' }: LeafletMapProps) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);

  useEffect(() => {
    if (!containerRef.current) return;
    if (!mapRef.current) {
      mapRef.current = L.map(containerRef.current, { scrollWheelZoom: false }).setView([21.5, 79.0], 5);
      L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
        attribution: '&copy; OpenStreetMap &copy; CARTO',
        maxZoom: 18,
      }).addTo(mapRef.current);
    }

    const map = mapRef.current;
    const layer = L.layerGroup().addTo(map);
    const bounds: [number, number][] = [];

    routes.forEach((r) => {
      // Smooth curved arc midpoint
      const midLat = (r.from[0] + r.to[0]) / 2 + Math.abs(r.from[1] - r.to[1]) * 0.08;
      const midLng = (r.from[1] + r.to[1]) / 2;
      const pts: [number, number][] = [];
      for (let t = 0; t <= 1; t += 0.08) {
        const lat = (1 - t) * (1 - t) * r.from[0] + 2 * (1 - t) * t * midLat + t * t * r.to[0];
        const lng = (1 - t) * (1 - t) * r.from[1] + 2 * (1 - t) * t * midLng + t * t * r.to[1];
        pts.push([lat, lng]);
      }
      L.polyline(pts, {
        color: r.color || '#38bdf8',
        weight: 2.5,
        opacity: 0.78,
        dashArray: r.dashed ? '6 6' : undefined,
      }).addTo(layer);
    });

    markers.forEach((m) => {
      bounds.push([m.lat, m.lng]);
      const icon = L.divIcon({
        className: 'ff-marker',
        html: `<div style="width:14px;height:14px;border-radius:9999px;background:${m.color || '#2f7df6'};border:2px solid #ffffff;box-shadow:0 0 12px ${m.color || '#2f7df6'}"></div>`,
        iconSize: [14, 14],
        iconAnchor: [7, 7],
      });
      const marker = L.marker([m.lat, m.lng], { icon }).addTo(layer);
      marker.bindPopup(`<strong>${m.label}</strong>${m.sublabel ? `<br/><span style="font-size:11px;color:#94a3b8">${m.sublabel}</span>` : ''}`);
      if (m.onClick) marker.on('click', m.onClick);
    });

    if (bounds.length > 0) {
      map.fitBounds(bounds, { padding: [36, 36], maxZoom: 13 });
    }

    return () => {
      map.removeLayer(layer);
    };
  }, [markers, routes]);

  useEffect(() => {
    return () => {
      mapRef.current?.remove();
      mapRef.current = null;
    };
  }, []);

  return <div ref={containerRef} style={{ height }} className="w-full overflow-hidden rounded-2xl border border-white/10" />;
};

export default LeafletMap;
