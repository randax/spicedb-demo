"use client";

import React, { createContext, useContext, useState, useCallback, useEffect } from "react";

interface TourContextType {
  isTourActive: boolean;
  startTour: () => void;
  stopTour: () => void;
  hasSeenTour: boolean;
}

const TourContext = createContext<TourContextType>({
  isTourActive: false,
  startTour: () => {},
  stopTour: () => {},
  hasSeenTour: false,
});

export function useTour() {
  return useContext(TourContext);
}

export function TourProvider({ children }: { children: React.ReactNode }) {
  const [isTourActive, setIsTourActive] = useState(false);
  const [hasSeenTour, setHasSeenTour] = useState(true);

  useEffect(() => {
    const seen = localStorage.getItem("hasSeenTour");
    if (!seen) {
      setHasSeenTour(false);
      setIsTourActive(true);
    }
  }, []);

  const startTour = useCallback(() => {
    setIsTourActive(true);
  }, []);

  const stopTour = useCallback(() => {
    setIsTourActive(false);
    setHasSeenTour(true);
    localStorage.setItem("hasSeenTour", "true");
  }, []);

  return (
    <TourContext.Provider value={{ isTourActive, startTour, stopTour, hasSeenTour }}>
      {children}
    </TourContext.Provider>
  );
}
