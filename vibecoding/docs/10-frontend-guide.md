# Frontend Guide

This document describes the frontend structure, design patterns, and implementation of the Vibe Task Tracker UI.

---

## Overview

The frontend is a **vanilla HTML/CSS/JavaScript** single-page app (SPA) with **no build step** required. It communicates with the backend at `/api/jobs` and `/api/tasks`.

**Goals:**
- Minimal dependencies (no frameworks)
- Self-contained (all code in one file)
- Easy to follow for workshop participants
- Responsive and accessible

---

## File Structure

```
public/
  index.html              # Single HTML file with embedded CSS and JavaScript
```

That's it. The entire frontend is one file for simplicity and easy modification during the workshop.

---

## HTML Structure

### Page Layout

```html
<body>
  <div class="container">
    <header>
      <h1>Job Application Tracker</h1>
      <p class="subtitle">Track your applications through the hiring pipeline</p>
    </header>

    <main>
      <!-- Add Form Section -->
      <section class="form-section">
        <form id="applicationForm">
          <!-- Input fields -->
        </form>
      </section>

      <!-- Filter Tabs -->
      <section class="filter-section">
        <div class="filter-tabs">
          <!-- Status filter buttons -->
        </div>
      </section>

      <!-- Applications List -->
      <section class="applications-section">
        <div id="applicationsList" class="applications-grid">
          <!-- Application cards rendered here (empty initially) -->
        </div>
      </section>

      <!-- Summary Stats -->
      <footer class="summary-bar">
        <!-- Total counts per status -->
      </footer>
    </main>
  </div>

  <style>
    /* Embedded CSS */
  </style>

  <script>
    // Embedded JavaScript
  </script>
</body>
```

---

## CSS Styling

### Design System

| Aspect | Value | Purpose |
|--------|-------|---------|
| **Font** | `-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif` | Native OS font stack (modern browsers) |
| **Spacing base** | `1rem` (16px) | Consistent padding/margin unit |
| **Border radius** | `8px` | Soft, rounded corners |
| **Shadow** | `0 2px 8px rgba(0, 0, 0, 0.1)` | Subtle depth |
| **Transition** | `0.2s ease` | Smooth hover/state changes |

### Color Palette

| Status | Color | Hex | Usage |
|--------|-------|-----|-------|
| APPLIED | Blue | `#0066cc` | Initial status (neutral) |
| INTERVIEW | Amber | `#ff9800` | Active interest (warning) |
| OFFER | Green | `#28a745` | Positive outcome |
| REJECTED | Red | `#dc3545` | Negative outcome |
| Background | White/Gray | `#ffffff` / `#f8f9fa` | Page background |
| Text | Dark Gray | `#333333` | Primary text |
| Border | Light Gray | `#e0e0e0` | Subtle dividers |

### Responsive Breakpoints

- **Desktop:** Full sidebar layout (cards in grid)
- **Tablet (< 768px):** Single column, collapsible sidebar
- **Mobile (< 480px):** Full-width cards, stacked controls

---

## JavaScript Architecture

### Core Modules

#### 1. **State Management**
```javascript
const state = {
  applications: [],      // Array of application objects from API
  currentFilter: null,   // Currently selected status filter (or null for all)
  isLoading: false       // Loading state for UI feedback
};
```

#### 2. **API Communication**

**Base URL:** `/api/jobs`

```javascript
const api = {
  // Fetch all applications
  async getAll(status = null) {
    const url = status ? `/api/jobs?status=${status}` : '/api/jobs';
    const response = await fetch(url);
    return response.json();
  },

  // Create a new application
  async create(company, role, notes) {
    const response = await fetch('/api/jobs', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ company, role, notes })
    });
    return response.json();
  },

  // Update application (partial)
  async update(id, updates) {
    const response = await fetch(`/api/jobs/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(updates)
    });
    return response.json();
  },

  // Change status only
  async updateStatus(id, status) {
    const response = await fetch(`/api/jobs/${id}/status`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status })
    });
    return response.json();
  },

  // Delete an application
  async delete(id) {
    return fetch(`/api/jobs/${id}`, { method: 'DELETE' });
  }
};
```

#### 3. **UI Rendering**

```javascript
function renderApplications(applications) {
  const list = document.getElementById('applicationsList');
  
  if (applications.length === 0) {
    list.innerHTML = '<p class="empty-message">No applications yet. Add one to get started!</p>';
    return;
  }

  list.innerHTML = applications.map(app => `
    <article class="application-card status-${app.status.toLowerCase()}">
      <div class="card-header">
        <h3>${app.company}</h3>
        <span class="date">${new Date(app.appliedAt).toLocaleDateString()}</span>
      </div>
      <p class="role">${app.role}</p>
      ${app.notes ? `<p class="notes">${escapeHtml(app.notes)}</p>` : ''}
      <div class="card-controls">
        <select class="status-select" data-id="${app.id}" value="${app.status}">
          <option value="APPLIED">Applied</option>
          <option value="INTERVIEW">Interview</option>
          <option value="OFFER">Offer</option>
          <option value="REJECTED">Rejected</option>
        </select>
        <button class="delete-btn" data-id="${app.id}" title="Delete">×</button>
      </div>
    </article>
  `).join('');
  
  attachEventListeners();
}
```

#### 4. **Event Handling**

```javascript
function attachEventListeners() {
  // Status change dropdown
  document.querySelectorAll('.status-select').forEach(select => {
    select.addEventListener('change', async (e) => {
      const id = e.target.dataset.id;
      const newStatus = e.target.value;
      await api.updateStatus(id, newStatus);
      await loadApplications(state.currentFilter);
    });
  });

  // Delete button
  document.querySelectorAll('.delete-btn').forEach(btn => {
    btn.addEventListener('click', async (e) => {
      const id = e.target.dataset.id;
      if (confirm('Delete this application?')) {
        await api.delete(id);
        await loadApplications(state.currentFilter);
      }
    });
  });
}
```

#### 5. **Form Submission**

```javascript
document.getElementById('applicationForm').addEventListener('submit', async (e) => {
  e.preventDefault();

  const company = document.getElementById('company').value.trim();
  const role = document.getElementById('role').value.trim();
  const notes = document.getElementById('notes').value.trim();

  if (!company || !role) {
    alert('Company and role are required');
    return;
  }

  try {
    await api.create(company, role, notes || undefined);
    document.getElementById('applicationForm').reset();
    await loadApplications(state.currentFilter);
  } catch (error) {
    alert(`Error: ${error.message}`);
  }
});
```

#### 6. **Filter Tabs**

```javascript
function renderFilterTabs() {
  const filters = [
    { label: 'All', value: null },
    { label: 'Applied', value: 'APPLIED' },
    { label: 'Interview', value: 'INTERVIEW' },
    { label: 'Offer', value: 'OFFER' },
    { label: 'Rejected', value: 'REJECTED' }
  ];

  document.querySelectorAll('.filter-tab').forEach(tab => {
    tab.addEventListener('click', async (e) => {
      const filter = e.target.dataset.filter || null;
      state.currentFilter = filter;
      await loadApplications(filter);
      
      // Update active tab
      document.querySelectorAll('.filter-tab').forEach(t => t.classList.remove('active'));
      e.target.classList.add('active');
    });
  });
}
```

---

## User Workflows

### Adding an Application

1. User fills in **Company** and **Role** fields (required)
2. Optionally adds **Notes** (e.g., referrer, posting URL)
3. Clicks **Add Application** button
4. Form is cleared; new application appears at the top of the list
5. Status defaults to **APPLIED**

### Changing Status

1. User opens the **status dropdown** in a card
2. Selects a new status (INTERVIEW, OFFER, REJECTED)
3. Dropdown change triggers `PATCH /api/jobs/{id}/status`
4. Card color updates immediately
5. `updatedAt` timestamp is refreshed on the backend

### Filtering by Status

1. User clicks a **filter tab** at the top (Applied, Interview, Offer, Rejected)
2. List updates to show only applications with that status
3. Tab button highlights as active
4. Clicking **All** shows all applications

### Deleting an Application

1. User clicks the **× button** in the top-right of a card
2. Browser shows a confirmation dialog
3. On confirm: `DELETE /api/jobs/{id}`
4. Card is removed from the list

### Summary Bar

Shows totals for each status:
- **Applied:** X
- **Interviews:** X  
- **Offers:** X
- **Rejected:** X
- **Total:** X

Updates automatically after any action (add, update, delete).

---

## Component Hierarchy

```
<body>
├── <header> — Title & subtitle
├── <main>
│   ├── <section class="form-section">
│   │   └── <form id="applicationForm"> — Add form
│   ├── <section class="filter-section">
│   │   └── Filter tabs (All, Applied, Interview, etc.)
│   ├── <section class="applications-section">
│   │   └── <div id="applicationsList"> — Grid of cards
│   │       └── <article class="application-card"> (repeats for each app)
│   │           ├── Company name
│   │           ├── Role
│   │           ├── Notes (optional)
│   │           ├── Status dropdown
│   │           └── Delete button
│   └── <footer class="summary-bar"> — Totals per status
└── <style> & <script>
```

---

## Accessibility

### Semantic HTML
- Use `<form>`, `<label>`, `<button>`, `<article>` for semantic meaning
- `<select>` for status changes (native, keyboard-accessible)
- Button with `title` attribute for delete × button

### Color & Contrast
- Status colors pass WCAG AA contrast (font size > 14px)
- Blue links meet contrast minimums
- No color-only indicators (include text labels)

### Keyboard Navigation
- **Tab key:** Navigate through form fields, buttons, dropdowns
- **Enter key:** Submit form, activate buttons
- **Delete button:** Focus-visible outline

---

## Error Handling

### Network Errors
```javascript
try {
  await api.create(company, role, notes);
} catch (error) {
  console.error('Create failed:', error);
  alert('Failed to add application. Please try again.');
}
```

### API Validation Errors
```javascript
const response = await fetch('/api/jobs', { method: 'POST', body: JSON.stringify(data) });
if (!response.ok) {
  const { error } = await response.json();
  alert(`Error: ${error}`);
}
```

### Optimistic UI Updates (Consider for Future)
- For better UX, update UI immediately on user action
- Revert if the API call fails
- (Not currently implemented to keep code simple)

---

## Performance Considerations

### Load Optimization
- **Single HTTP request on load:** `GET /api/jobs` fetches all applications
- **Filtered requests:** `GET /api/jobs?status=X` filters server-side
- **No pagination:** Works for typical workshop dataset (< 100 applications)

### Rendering Optimization
- **DOM creation:** Uses template literals + `.map()` for efficient rendering
- **Event delegation:** Could be added for large lists (currently per-card)
- **Re-render on change:** Full page re-render keeps code simple; optimize if needed

### CSS Optimization
- **Inline CSS:** Elimates network requests; single file load
- **No animations on page load:** Reduces perceived delay
- **Native form controls:** Better mobile UX than custom inputs

---

## Customization Tips

### Changing Colors
Edit the CSS variables or inline styles:
```css
.application-card.status-interview {
  border-left: 4px solid #ff9800; /* Change interview color */
}
```

### Adding Fields
1. Add input to form: `<input name="newField">`
2. Extract in submit handler: `const newField = document.getElementById('newField').value;`
3. Send in API call: `await api.create(company, role, notes, newField);`
4. Display in card: `` <p class="new-field">${app.newField}</p> ``

### Changing Layout
- **Grid columns:** Edit `.applications-grid { grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); }`
- **Card styling:** Modify `.application-card` CSS for different shapes, shadows, borders

---

## Testing the Frontend

### Manual Testing Checklist
- [ ] Page loads without errors
- [ ] Add form accepts input
- [ ] Submit creates an application (visible in list)
- [ ] Status dropdown changes status and updates card color
- [ ] Filter tabs show correct applications
- [ ] Delete button removes application with confirmation
- [ ] Summary bar shows correct totals
- [ ] Empty state message shows when no applications

### Browser Console Errors
Open DevTools (F12) and check:
- No 404 errors loading resources
- No CORS errors calling `/api/jobs`
- No JavaScript syntax errors

### Responsive Testing
- **Desktop (1200px+):** Cards in 3-column grid
- **Tablet (768px):** Cards in 2-column grid
- **Mobile (< 480px):** Cards in 1 column, full-width

---

## Future Enhancements

### Phase 2
- [ ] Inline edit fields (company, role, notes)
- [ ] Date range filters
- [ ] Sort applications (by date, company, status)
- [ ] Notes as expandable/modal popup
- [ ] Bulk actions (delete multiple, change status for multiple)

### Phase 3
- [ ] Local storage persistence (fallback if API is down)
- [ ] Export to CSV
- [ ] Statistics dashboard (charts, trends)
- [ ] Reminder notifications (follow-up dates)
- [ ] Integration with email (send follow-up from UI)

### Phase 4 (Modernization)
- [ ] React/Vue/Svelte rewrite (for comparison)
- [ ] Service Worker for offline support
- [ ] WebAssembly for performance-critical code
- [ ] GraphQL API layer
