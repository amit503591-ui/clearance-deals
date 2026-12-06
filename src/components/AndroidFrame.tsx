import React, { useState, useEffect } from 'react';
import { Wifi, WifiOff, BatteryCharging, Signal } from 'lucide-react';
import { useTheme } from '../context/ThemeContext';

interface AndroidFrameProps {
  children: React.ReactNode;
  isOnline: boolean;
}

export const AndroidFrame: React.FC<AndroidFrameProps> = ({ children, isOnline }) => {
  const { isAMOLED, isDark } = useTheme();
  const [currentTime, setCurrentTime] = useState<string>('12:00');

  useEffect(() => {
    const updateTime = () => {
      const now = new Date();
      setCurrentTime(
        now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false })
      );
    };
    updateTime();
    const interval = setInterval(updateTime, 30000);
    return () => clearInterval(interval);
  }, []);

  return (
    <div
      className={`h-screen h-[100dvh] max-h-[100dvh] w-full flex flex-col items-center justify-center overflow-hidden transition-colors duration-200 selection:bg-rose-500 selection:text-white ${
        isAMOLED
          ? 'bg-black text-slate-100'
          : isDark
          ? 'bg-slate-950 text-slate-100'
          : 'bg-slate-200 text-slate-900'
      }`}
    >
      {/* Android-Only Handset Viewport: Edge-to-edge on Android screens, native handset frame on wide preview monitors */}
      <div
        className={`w-full h-full flex-1 min-h-0 flex flex-col overflow-hidden transition-all duration-300 md:my-4 md:max-w-[430px] md:max-h-[92dvh] md:rounded-[44px] md:border-[10px] md:shadow-[0_25px_60px_-15px_rgba(0,0,0,0.45),0_0_0_1px_rgba(0,0,0,0.08)] ${
          isAMOLED
            ? 'bg-black md:border-neutral-900'
            : isDark
            ? 'bg-slate-950 md:border-slate-800'
            : 'bg-slate-50 md:border-slate-300'
        }`}
      >
        {/* Android Status Bar (Visible on preview bezel; edge-to-edge on native Android phones) */}
        <div
          className={`hidden md:flex w-full backdrop-blur-md px-6 pt-2.5 pb-2 items-center justify-between text-xs font-semibold select-none z-40 border-b shrink-0 transition-colors duration-200 ${
            isAMOLED
              ? 'bg-black/95 border-neutral-850 text-slate-300'
              : isDark
              ? 'bg-slate-950/95 border-slate-800/40 text-slate-300'
              : 'bg-white/95 border-slate-200 text-slate-700'
          }`}
        >
          <span>{currentTime}</span>

          {/* Front Camera Punch Hole */}
          <div className="w-4 h-4 rounded-full bg-black border border-neutral-700 shadow-inner flex items-center justify-center">
            <div className="w-1.5 h-1.5 rounded-full bg-neutral-900" />
          </div>

          {/* Android System Icons */}
          <div
            className={`flex items-center gap-2 ${
              isDark ? 'text-slate-300' : 'text-slate-700'
            }`}
          >
            {isOnline ? (
              <Wifi className="w-3.5 h-3.5" />
            ) : (
              <WifiOff className="w-3.5 h-3.5 text-amber-500" />
            )}
            <Signal className="w-3.5 h-3.5" />
            <div className="flex items-center gap-0.5">
              <span className={`text-[10px] ${isDark ? 'text-slate-400' : 'text-slate-500'}`}>
                98%
              </span>
              <BatteryCharging className="w-4 h-4 text-emerald-500" />
            </div>
          </div>
        </div>

        {/* Android App Screen Viewport */}
        <div
          className={`flex-1 min-h-0 h-full w-full flex flex-col relative overflow-hidden transition-colors duration-200 ${
            isAMOLED ? 'bg-black' : isDark ? 'bg-slate-950' : 'bg-slate-50'
          }`}
        >
          {children}
        </div>

        {/* Android Gesture Navigation Pill */}
        <div
          className={`hidden md:flex w-full py-1.5 justify-center items-center select-none pointer-events-none z-40 shrink-0 ${
            isAMOLED ? 'bg-black' : isDark ? 'bg-slate-950' : 'bg-white'
          }`}
        >
          <div
            className={`w-32 h-1 rounded-full ${
              isDark ? 'bg-neutral-600' : 'bg-slate-300'
            }`}
          />
        </div>
      </div>
    </div>
  );
};
