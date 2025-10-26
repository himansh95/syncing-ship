# Modern UI Design Outline for Samsung Health to Strava Sync App

## Overview
This document outlines the proposed user interface for the revamped app, focusing exclusively on fetching exercise data from Samsung Health and uploading it to Strava. The design aims for a sleek, modern look with intuitive navigation and minimal clutter.

## General Design Principles
- Clean, minimalist layout
- Consistent color palette (consider dark mode support)
- Large, readable fonts
- Smooth transitions and animations
- Use of cards and rounded elements for a modern feel
- Consider emojis for quick visual cues, but use custom icons for a more professional look

## Emoji vs. Icons
- **Emojis:** Fun, quick to implement, universally recognized, but may look inconsistent across devices and lack brand identity.
- **Icons:** Professional, consistent, customizable, and better for accessibility. Recommended for main navigation and actions. Emojis can be used sparingly for status or feedback.

## Screens

### 1. Home Screen
- **Purpose:** Dashboard for recent exercise syncs and quick actions
- **Features:**
  - Welcome message
  - Summary card: Last sync status, number of exercises synced
  - Button: "Sync Now" (prominent)
  - List of recent activities (with type, date, status)
  - Status indicators (success, error, pending)
  - Quick link to Settings

### 2. Settings Screen
- **Purpose:** Manage app preferences and integrations
- **Features:**
  - Samsung Health connection status
  - Strava account connection status
  - Button: "Reconnect" or "Disconnect" for each service
  - Toggle: Dark mode
  - Option: Notification preferences
  - About section (app version, privacy policy)

### 3. Activity Details Screen
- **Purpose:** View details of a specific synced exercise
- **Features:**
  - Exercise type, date, duration, distance, calories
  - Sync status (with icon/emoji)
  - Button: "View on Strava"
  - Option: Retry sync if failed

### 4. Sync History Screen (Optional)
- **Purpose:** View all past syncs and their statuses
- **Features:**
  - List of all sync attempts
  - Filter by date, status, exercise type

## Navigation
- Bottom navigation bar (Home, History, Settings)
- Use icons for navigation (consider custom SVGs for consistency)

## Visual Elements
- Use cards for grouping information
- Rounded buttons and input fields
- Subtle shadows for depth
- Status colors: Green (success), Red (error), Yellow (pending)

## Accessibility
- High contrast mode
- Large touch targets
- Descriptive labels for all icons/emojis

## Example Emoji Usage
- ✅ for success
- ⚠️ for warning
- 🔄 for syncing
- 🏃‍♂️, 🚴‍♀️, 🏊‍♂️ for activity types (optional)

## Next Steps
- Create wireframes for each screen
- Decide on color palette and typography
- Choose icon set or emoji strategy
- Implement navigation structure

---

This outline provides a foundation for the new UI. Wireframes and detailed design specs can be created based on this document.
