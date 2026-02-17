"use client";

import React, { useCallback } from "react";
import Joyride, { CallBackProps, STATUS, Step } from "react-joyride";
import { useTour } from "./TourProvider";

const TOUR_STEPS: Step[] = [
  {
    target: "body",
    placement: "center",
    title: "Welcome to Gitty!",
    content:
      "Gitty is a GitHub clone that demonstrates fine-grained authorization with SpiceDB. " +
      "This tour will walk you through the key features and authorization patterns.",
    disableBeacon: true,
  },
  {
    target: '[data-tour="dashboard"]',
    title: "Dashboard",
    content:
      "The dashboard shows your organizations, repositories, and recent activity. " +
      "Access to each item is controlled by SpiceDB permissions.",
    disableBeacon: true,
  },
  {
    target: '[data-tour="organizations"]',
    title: "Organizations & Hierarchical Permissions",
    content:
      "Organizations contain teams and repositories. Users can be owners, admins, or members. " +
      "Permissions flow down through the hierarchy — an org admin can manage all teams and repos.",
    disableBeacon: true,
  },
  {
    target: '[data-tour="teams"]',
    title: "Team Hierarchy & Inherited Access",
    content:
      "Teams can be nested (e.g., Engineering → Backend → Platform). " +
      "Members of child teams are effective members of parent teams, inheriting their permissions.",
    disableBeacon: true,
  },
  {
    target: '[data-tour="repositories"]',
    title: "Repository Access Control",
    content:
      "Repository access is granted via teams or directly to users. " +
      "Permissions are additive — if you have write via a team AND admin directly, you get admin.",
    disableBeacon: true,
  },
  {
    target: '[data-tour="pull-requests"]',
    title: "PR Approval Workflow",
    content:
      "Pull requests respect branch protection rules: required approvals, code owner review, " +
      "and team-specific requirements. SpiceDB enforces who can approve and merge.",
    disableBeacon: true,
  },
  {
    target: '[data-tour="debug-panel"]',
    title: "SpiceDB Debug Panel",
    content:
      "Toggle the debug panel to see SpiceDB permission checks in real-time. " +
      "It shows the relationships evaluated, the permission path, and the final decision.",
    disableBeacon: true,
  },
  {
    target: '[href="/playground"]',
    title: "SpiceDB Playground",
    content:
      "Explore and modify the SpiceDB schema, test permissions, and manage relationships in real-time. " +
      "Use the Playground to experiment with authorization policies interactively.",
    disableBeacon: true,
  },
];

export function InteractiveTour() {
  const { isTourActive, stopTour } = useTour();

  const handleCallback = useCallback(
    (data: CallBackProps) => {
      const { status } = data;
      if (status === STATUS.FINISHED || status === STATUS.SKIPPED) {
        stopTour();
      }
    },
    [stopTour]
  );

  if (!isTourActive) return null;

  return (
    <Joyride
      steps={TOUR_STEPS}
      callback={handleCallback}
      continuous
      showProgress
      showSkipButton
      scrollToFirstStep
      disableOverlayClose
      styles={{
        options: {
          arrowColor: "#1f2937",
          backgroundColor: "#1f2937",
          primaryColor: "#6366f1",
          textColor: "#f3f4f6",
          zIndex: 10000,
        },
        tooltip: {
          borderRadius: "0.75rem",
          padding: "1.25rem",
        },
        tooltipTitle: {
          fontSize: "1.125rem",
          fontWeight: 600,
        },
        tooltipContent: {
          fontSize: "0.875rem",
          lineHeight: "1.5",
        },
        buttonNext: {
          backgroundColor: "#6366f1",
          borderRadius: "0.5rem",
          padding: "0.5rem 1rem",
          fontSize: "0.875rem",
        },
        buttonBack: {
          color: "#9ca3af",
          fontSize: "0.875rem",
        },
        buttonSkip: {
          color: "#6b7280",
          fontSize: "0.875rem",
        },
      }}
      locale={{
        back: "Previous",
        close: "Close",
        last: "Finish Tour",
        next: "Next",
        skip: "Skip Tour",
      }}
    />
  );
}
