import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../services/api.service';
import { ServiceCategory, Location, Skill, ListingType, Seniority, RequirementType } from '../../models/models';

@Component({
  selector: 'app-listing-create',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <div class="container create-page">
      <div class="create-header">
        <h1>{{ editingListingId ? 'Edit Listing' : 'Post a New Listing' }}</h1>
        <p>{{ editingListingId ? 'Update requirements, budget, location, or required skills' : 'Connect with vetted Ethiopian professionals, freelancers, and trade specialists' }}</p>
      </div>

      <div class="card create-card">
        <!-- Step 1: Category Pillar Selection -->
        <div class="form-section">
          <h3>1. Select Marketplace Pillar</h3>
          <div class="type-selector-grid">
            <div class="type-card" [class.selected]="listingType === 'JOB'" (click)="onPillarChange('JOB')">
              <div class="type-icon">💼</div>
              <div class="type-title">Employment</div>
              <p class="type-desc">Full-time or part-time staff positions for software companies and organizations</p>
            </div>

            <div class="type-card" [class.selected]="listingType === 'FREELANCE_PROJECT'" (click)="onPillarChange('FREELANCE_PROJECT')">
              <div class="type-icon">💻</div>
              <div class="type-title">Freelance Project</div>
              <p class="type-desc">Contract or milestone-based deliverables (Web apps, designs, translation)</p>
            </div>

            <div class="type-card" [class.selected]="listingType === 'LOCAL_SERVICE_REQUEST'" (click)="onPillarChange('LOCAL_SERVICE_REQUEST')">
              <div class="type-icon">🔧</div>
              <div class="type-title">Local Service Request</div>
              <p class="type-desc">On-site specialized trade or technician assistance (Electricians, plumbing, tutoring)</p>
            </div>
          </div>
        </div>

        <!-- Step 2: Basic Details -->
        <div class="form-section">
          <h3>
            2. 
            <span *ngIf="listingType === 'JOB'">Job Opening Details</span>
            <span *ngIf="listingType === 'FREELANCE_PROJECT'">Freelance Project Scope</span>
            <span *ngIf="listingType === 'LOCAL_SERVICE_REQUEST'">Service Request Details</span>
          </h3>

          <div class="form-group">
            <label class="form-label">
              {{ listingType === 'JOB' ? 'Job Title *' : (listingType === 'FREELANCE_PROJECT' ? 'Project Title *' : 'Service Needed *') }}
            </label>
            <input 
              type="text" 
              [(ngModel)]="title" 
              class="form-input" 
              [placeholder]="listingType === 'JOB' ? 'e.g. Senior Java Backend Architect' : (listingType === 'FREELANCE_PROJECT' ? 'e.g. Flutter Mobile E-Commerce App' : 'e.g. House Rewiring & Circuit Breaker Repair')" 
            />
          </div>

          <div class="form-group">
            <label class="form-label">
              {{ listingType === 'JOB' ? 'Role Description & Requirements *' : (listingType === 'FREELANCE_PROJECT' ? 'Project Deliverables & Milestones *' : 'Issue Description & Work Required *') }}
            </label>
            <textarea 
              [(ngModel)]="description" 
              rows="5" 
              class="form-textarea" 
              [placeholder]="listingType === 'JOB' ? 'Describe responsibilities, day-to-day work, qualifications, and benefits...' : (listingType === 'FREELANCE_PROJECT' ? 'Detail the scope of work, expected deliverables, milestones, and tech stack...' : 'Describe what needs fixing or building, site conditions, and preferred schedule...')"></textarea>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div class="form-group">
              <label class="form-label">
                {{ listingType === 'LOCAL_SERVICE_REQUEST' ? 'Trade Category *' : 'Industry / Domain Category' }}
              </label>
              <select [(ngModel)]="serviceCategoryId" class="form-select">
                <option [ngValue]="null">Select category...</option>
                <option *ngFor="let c of categories" [ngValue]="c.id">{{ c.name }}</option>
                <option value="__OTHER__">➕ Other (Add custom category...)</option>
              </select>
              <div *ngIf="serviceCategoryId === '__OTHER__'" class="custom-other-box">
                <input
                  type="text"
                  [(ngModel)]="customCategoryName"
                  class="form-input"
                  placeholder="Enter custom category (e.g. Solar Energy, Architecture, Poultry)..."
                />
              </div>
            </div>

            <div class="form-group">
              <label class="form-label">
                {{ listingType === 'LOCAL_SERVICE_REQUEST' ? 'Service Location (Addis Ababa Sub-City / Region) *' : 'Location' }}
              </label>
              <select [(ngModel)]="locationId" class="form-select">
                <option [ngValue]="null">Select location...</option>
                <option *ngFor="let loc of locations" [ngValue]="loc.id">{{ loc.name }} ({{ loc.region }})</option>
                <option value="__OTHER__">➕ Other (Add custom location...)</option>
              </select>
              <div *ngIf="locationId === '__OTHER__'" class="custom-other-box custom-loc-grid">
                <input
                  type="text"
                  [(ngModel)]="customLocationName"
                  class="form-input"
                  placeholder="City / Sub-city / Town (e.g. Bishoftu, Bole Bulbula)..."
                />
                <input
                  type="text"
                  [(ngModel)]="customLocationRegion"
                  class="form-input"
                  placeholder="Region (optional, e.g. Oromia, Addis Ababa)"
                />
              </div>
            </div>
          </div>

          <div class="grid gap-4" [ngClass]="listingType === 'LOCAL_SERVICE_REQUEST' ? 'grid-cols-2' : 'grid-cols-3'">
            <!-- Remote option: Not relevant for local on-site physical trades -->
            <div class="form-group" *ngIf="listingType !== 'LOCAL_SERVICE_REQUEST'">
              <label class="form-label">Work Arrangement</label>
              <select [(ngModel)]="isRemote" class="form-select">
                <option [ngValue]="false">On-Site Only</option>
                <option [ngValue]="true">Remote / Hybrid Allowed</option>
              </select>
            </div>

            <div class="form-group">
              <label class="form-label">
                {{ listingType === 'LOCAL_SERVICE_REQUEST' ? 'Service Schedule / Urgency' : 'Availability / Commitment' }}
              </label>
              <select [(ngModel)]="availabilityRequired" class="form-select">
                <ng-container *ngIf="listingType === 'JOB'">
                  <option value="FULL_TIME">Full Time (40 hrs/wk)</option>
                  <option value="PART_TIME">Part Time (20 hrs/wk)</option>
                </ng-container>
                <ng-container *ngIf="listingType === 'FREELANCE_PROJECT'">
                  <option value="ONE_OFF">Fixed Milestone Contract</option>
                  <option value="HOURLY">Hourly Retainer</option>
                  <option value="PART_TIME">Part-Time Ongoing</option>
                </ng-container>
                <ng-container *ngIf="listingType === 'LOCAL_SERVICE_REQUEST'">
                  <option value="ONE_OFF">Emergency / Immediate Dispatch</option>
                  <option value="HOURLY">Scheduled Day Service</option>
                  <option value="PART_TIME">Recurring Maintenance</option>
                </ng-container>
                <option value="__OTHER__">➕ Other (Specify custom availability...)</option>
              </select>
              <div *ngIf="availabilityRequired === '__OTHER__'" class="custom-other-box">
                <input
                  type="text"
                  [(ngModel)]="customAvailability"
                  class="form-input"
                  placeholder="e.g. Weekends Only, Night Shift, 3 Days/Week..."
                />
              </div>
            </div>

            <div class="form-group" *ngIf="listingType === 'JOB' || listingType === 'FREELANCE_PROJECT'">
              <label class="form-label">Experience Level Required</label>
              <select [(ngModel)]="seniority" class="form-select">
                <option value="ANY">Any / Flexible</option>
                <option value="JUNIOR">Junior (1-2 yrs)</option>
                <option value="MID">Mid-Level (3-4 yrs)</option>
                <option value="SENIOR">Senior (5+ yrs)</option>
              </select>
            </div>
          </div>
        </div>

        <!-- Step 3: Required & Preferred Skills -->
        <div class="form-section">
          <h3>
            3. 
            <span *ngIf="listingType === 'JOB'">Required & Preferred Qualifications</span>
            <span *ngIf="listingType === 'FREELANCE_PROJECT'">Required Technical Stack & Skills</span>
            <span *ngIf="listingType === 'LOCAL_SERVICE_REQUEST'">Required Trade Skills & Certifications</span>
          </h3>
          <p class="section-hint">
            {{ listingType === 'LOCAL_SERVICE_REQUEST' 
                ? 'Specify required trade capabilities (e.g. Electrical wiring, plumbing, HVAC) for local dispatch matching.' 
                : 'Add skills used by the AI semantic engine to rank and match top Ethiopian candidate profiles.' }}
          </p>

          <div class="add-skill-box">
            <select [(ngModel)]="newSkillId" class="form-select flex-1">
              <option [ngValue]="null">Choose a skill to add...</option>
              <option *ngFor="let sk of availableSkills" [ngValue]="sk.id">{{ sk.name }} ({{ sk.category }})</option>
              <option value="__OTHER__">➕ Other (Add custom skill...)</option>
            </select>
            <input
              *ngIf="newSkillId === '__OTHER__'"
              type="text"
              [(ngModel)]="customSkillInput"
              (keyup.enter)="addSkill()"
              class="form-input flex-1"
              placeholder="Enter custom skill name (e.g. Solar Inverter Setup)..."
            />
            <select [(ngModel)]="newSkillRequirement" class="form-select" style="width: 160px;">
              <option value="REQUIRED">Required</option>
              <option value="PREFERRED">Preferred</option>
            </select>
            <button (click)="addSkill()" [disabled]="!canAddSkill()" class="btn btn-secondary">+ Add Skill</button>
          </div>

          <div class="selected-skills-list" *ngIf="selectedSkills.length > 0">
            <div *ngFor="let s of selectedSkills; let i = index" class="selected-skill-card">
              <div>
                <strong>{{ s.skillName }}</strong>
                <span *ngIf="s.customSkillName" class="badge-custom-item">Custom</span>
                <span class="badge" [ngClass]="s.requirement === 'REQUIRED' ? 'badge-job' : 'badge-local'" style="margin-left: 0.5rem;">
                  {{ s.requirement }}
                </span>
              </div>
              <div class="skill-weight-control">
                <label>Weight: {{ s.weight }}</label>
                <input type="range" min="0.1" max="1.0" step="0.1" [(ngModel)]="s.weight" />
                <button (click)="removeSkill(i)" class="btn-remove">✕</button>
              </div>
            </div>
          </div>
        </div>

        <!-- Step 4: Budget -->
        <div class="form-section">
          <h3>
            4. 
            <span *ngIf="listingType === 'JOB'">Monthly Salary Range (ETB)</span>
            <span *ngIf="listingType === 'FREELANCE_PROJECT'">Escrow Project Budget (ETB)</span>
            <span *ngIf="listingType === 'LOCAL_SERVICE_REQUEST'">Service Fee / Labor Budget (ETB)</span>
          </h3>
          <p class="section-hint" *ngIf="listingType === 'FREELANCE_PROJECT'">
            Secured via Chapa/Telebirr Milestone Escrow. Funds are released upon deliverable approval.
          </p>
          <p class="section-hint" *ngIf="listingType === 'LOCAL_SERVICE_REQUEST'">
            Estimated labor and service cost. Materials can be quoted separately on-site.
          </p>
          <div class="grid grid-cols-2 gap-4">
            <div class="form-group">
              <label class="form-label">
                {{ listingType === 'JOB' ? 'Minimum Monthly Salary (ETB)' : 'Minimum Budget (ETB)' }}
              </label>
              <input type="number" [(ngModel)]="budgetMin" class="form-input" [placeholder]="listingType === 'JOB' ? 'e.g. 25000' : (listingType === 'FREELANCE_PROJECT' ? 'e.g. 15000' : 'e.g. 1500')" />
            </div>
            <div class="form-group">
              <label class="form-label">
                {{ listingType === 'JOB' ? 'Maximum Monthly Salary (ETB)' : 'Maximum Budget (ETB)' }}
              </label>
              <input type="number" [(ngModel)]="budgetMax" class="form-input" [placeholder]="listingType === 'JOB' ? 'e.g. 50000' : (listingType === 'FREELANCE_PROJECT' ? 'e.g. 35000' : 'e.g. 3500')" />
            </div>
          </div>
        </div>

        <div *ngIf="errorMessage" class="alert-danger" style="margin-bottom: 1rem;">
          {{ errorMessage }}
        </div>

        <div class="create-actions">
          <a *ngIf="editingListingId" routerLink="/listings/my" class="btn btn-secondary">
            Cancel
          </a>
          <button *ngIf="!editingListingId" (click)="submitListing(false)" [disabled]="submitting" class="btn btn-secondary">
            Save as Draft
          </button>
          <button *ngIf="editingListingId && existingStatus === 'DRAFT'" (click)="submitListing(false)" [disabled]="submitting" class="btn btn-secondary">
            {{ submitting ? 'Saving...' : 'Save Draft Changes' }}
          </button>
          <button (click)="submitListing(!editingListingId || existingStatus === 'DRAFT')" [disabled]="submitting || loadingExisting" class="btn btn-primary">
            {{ submitting ? 'Saving...' : (editingListingId ? (existingStatus === 'DRAFT' ? 'Save & Publish' : 'Save Changes') : 'Publish Listing Now') }}
          </button>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .create-page {
      padding: 2.5rem 1.5rem 5rem;
      max-width: 900px;
    }
    .create-header {
      margin-bottom: 2rem;
    }
    .create-card {
      background: #FFFFFF;
      padding: 2rem;
      display: flex;
      flex-direction: column;
      gap: 2.5rem;
    }
    .form-section {
      border-bottom: 1px solid var(--color-border);
      padding-bottom: 2rem;
    }
    .form-section:last-of-type {
      border-bottom: none;
      padding-bottom: 0;
    }
    .form-section h3 {
      margin-bottom: 1rem;
      font-size: 1.25rem;
    }
    .section-hint {
      font-size: 0.875rem;
      color: var(--color-slate);
      margin-bottom: 1rem;
    }
    .type-selector-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 1rem;
    }
    .type-card {
      border: 2px solid var(--color-border);
      border-radius: 10px;
      padding: 1.25rem;
      cursor: pointer;
      transition: all 0.2s ease;
      background: var(--color-surface-subtle);
    }
    .type-card:hover {
      border-color: var(--color-taupe);
    }
    .type-card.selected {
      border-color: var(--color-cyan);
      background: #FFFFFF;
      box-shadow: 0 4px 12px rgba(28, 184, 205, 0.15);
    }
    .type-icon {
      font-size: 1.75rem;
      margin-bottom: 0.5rem;
    }
    .type-title {
      font-weight: 700;
      color: var(--color-charcoal);
      margin-bottom: 0.25rem;
    }
    .type-desc {
      font-size: 0.775rem;
      color: #666;
      line-height: 1.4;
    }
    .add-skill-box {
      display: flex;
      gap: 0.75rem;
      margin-bottom: 1rem;
      flex-wrap: wrap;
    }
    .selected-skills-list {
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
    }
    .selected-skill-card {
      display: flex;
      justify-content: space-between;
      align-items: center;
      background: var(--color-surface-subtle);
      border: 1px solid var(--color-border);
      padding: 0.6rem 1rem;
      border-radius: 6px;
    }
    .skill-weight-control {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      font-size: 0.8rem;
    }
    .btn-remove {
      background: none;
      border: none;
      color: var(--color-slate);
      cursor: pointer;
      font-weight: 700;
    }
    .create-actions {
      display: flex;
      justify-content: flex-end;
      gap: 1rem;
      padding-top: 1.5rem;
    }
    .alert-danger {
      background-color: rgba(211, 47, 47, 0.12);
      color: var(--color-danger);
      padding: 0.75rem;
      border-radius: 6px;
      font-size: 0.85rem;
      font-weight: 600;
    }
    .custom-other-box {
      margin-top: 0.5rem;
      display: flex;
      flex-direction: column;
      gap: 0.4rem;
      background: #F8FAFC;
      padding: 0.5rem;
      border-radius: 8px;
      border: 1px dashed #94A3B8;
    }
    .custom-loc-grid {
      gap: 0.45rem;
    }
    .badge-custom-item {
      background: #EDE9FE;
      color: #5B21B6;
      font-size: 0.7rem;
      font-weight: 700;
      padding: 0.15rem 0.45rem;
      border-radius: 999px;
      margin-left: 0.4rem;
    }
    @media (max-width: 768px) {
      .type-selector-grid, .grid-cols-2, .grid-cols-3 {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class ListingCreateComponent implements OnInit {
  listingType: ListingType = 'JOB';
  title = '';
  description = '';
  serviceCategoryId: number | '__OTHER__' | null = null;
  customCategoryName = '';
  locationId: number | '__OTHER__' | null = null;
  customLocationName = '';
  customLocationRegion = '';
  isRemote = false;
  availabilityRequired = 'FULL_TIME';
  customAvailability = '';
  seniority: Seniority = 'MID';
  budgetMin?: number;
  budgetMax?: number;

  categories: ServiceCategory[] = [];
  locations: Location[] = [];
  availableSkills: Skill[] = [];

  selectedSkills: { skillId?: number; customSkillName?: string; skillName: string; requirement: RequirementType; weight: number }[] = [];
  newSkillId: number | '__OTHER__' | null = null;
  customSkillInput = '';
  newSkillRequirement: RequirementType = 'REQUIRED';

  onPillarChange(type: ListingType): void {
    this.listingType = type;
    if (this.availabilityRequired !== '__OTHER__') {
      if (type === 'JOB') {
        this.isRemote = false;
        this.availabilityRequired = 'FULL_TIME';
        this.seniority = 'MID';
      } else if (type === 'FREELANCE_PROJECT') {
        this.isRemote = true;
        this.availabilityRequired = 'ONE_OFF';
        this.seniority = 'MID';
      } else if (type === 'LOCAL_SERVICE_REQUEST') {
        this.isRemote = false; // Trades like electricians/plumbers must be on-site
        this.availabilityRequired = 'ONE_OFF';
        this.seniority = 'ANY';
      }
    }
  }

  editingListingId: string | null = null;
  existingStatus: string = 'DRAFT';
  loadingExisting = false;
  submitting = false;
  errorMessage = '';

  constructor(
    private apiService: ApiService,
    private router: Router,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    this.apiService.getCategories().subscribe(res => this.categories = res || []);
    this.apiService.getLocations().subscribe(res => this.locations = res || []);
    this.apiService.getSkills().subscribe(res => this.availableSkills = res || []);

    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.editingListingId = id;
      this.loadingExisting = true;
      this.apiService.getListing(id).subscribe({
        next: (listing: any) => {
          this.listingType = listing.listingType || 'JOB';
          this.title = listing.title || '';
          this.description = listing.description || '';
          this.serviceCategoryId = listing.serviceCategoryId ?? listing.serviceCategory?.id ?? null;
          this.locationId = listing.locationId ?? listing.location?.id ?? null;
          this.isRemote = !!(listing.isRemote ?? listing.remote);
          const stdAvail = ['FULL_TIME', 'PART_TIME', 'ONE_OFF', 'FLEXIBLE'];
          if (listing.availabilityRequired && !stdAvail.includes(listing.availabilityRequired)) {
            this.availabilityRequired = '__OTHER__';
            this.customAvailability = listing.availabilityRequired;
          } else {
            this.availabilityRequired = listing.availabilityRequired || 'FULL_TIME';
          }
          this.seniority = listing.seniority || 'MID';
          this.budgetMin = listing.budgetMin ?? undefined;
          this.budgetMax = listing.budgetMax ?? undefined;
          this.existingStatus = listing.status || 'OPEN';
          this.selectedSkills = (listing.skills || []).map((ls: any) => ({
            skillId: ls.skill?.id ?? ls.skillId,
            skillName: ls.skill?.name ?? ls.skillName ?? 'Skill',
            requirement: ls.requirement || 'REQUIRED',
            weight: ls.weight ?? 1.0
          }));
          this.loadingExisting = false;
        },
        error: () => {
          this.loadingExisting = false;
          this.errorMessage = 'Failed to load listing details for editing.';
        }
      });
    }
  }

  canAddSkill(): boolean {
    if (this.newSkillId === '__OTHER__') {
      return this.customSkillInput.trim().length > 0;
    }
    return this.newSkillId !== null;
  }

  addSkill(): void {
    if (this.newSkillId === '__OTHER__') {
      const name = this.customSkillInput.trim();
      if (!name) return;
      const alreadyAdded = this.selectedSkills.some(s => s.skillName.toLowerCase() === name.toLowerCase());
      if (!alreadyAdded) {
        const catalogMatch = this.availableSkills.find(sk => sk.name.toLowerCase() === name.toLowerCase());
        this.selectedSkills.push({
          skillId: catalogMatch ? catalogMatch.id : undefined,
          customSkillName: catalogMatch ? undefined : name,
          skillName: catalogMatch ? catalogMatch.name : name,
          requirement: this.newSkillRequirement,
          weight: 1.0
        });
      }
      this.customSkillInput = '';
      this.newSkillId = null;
      return;
    }
    if (!this.newSkillId) return;
    const found = this.availableSkills.find(s => s.id === this.newSkillId);
    if (found && !this.selectedSkills.some(s => s.skillId === found.id)) {
      this.selectedSkills.push({
        skillId: found.id,
        skillName: found.name,
        requirement: this.newSkillRequirement,
        weight: 1.0
      });
      this.newSkillId = null;
    }
  }

  removeSkill(index: number): void {
    this.selectedSkills.splice(index, 1);
  }

  submitListing(publish: boolean): void {
    if (!this.title.trim()) {
      this.errorMessage = 'Please enter a title for the listing.';
      return;
    }
    if (!this.description.trim()) {
      this.errorMessage = 'Please enter a description.';
      return;
    }
    if (this.serviceCategoryId === '__OTHER__' && !this.customCategoryName.trim()) {
      this.errorMessage = 'Please enter your custom category name.';
      return;
    }
    if (this.locationId === '__OTHER__' && !this.customLocationName.trim()) {
      this.errorMessage = 'Please enter your custom location name.';
      return;
    }
    if (this.availabilityRequired === '__OTHER__' && !this.customAvailability.trim()) {
      this.errorMessage = 'Please specify your custom availability or schedule.';
      return;
    }

    // If user typed a custom skill in the box without clicking "+ Add Skill", include it cleanly
    if (this.newSkillId === '__OTHER__' && this.customSkillInput.trim()) {
      this.addSkill();
    }

    this.submitting = true;
    this.errorMessage = '';

    const payload: any = {
      listingType: this.listingType,
      title: this.title,
      description: this.description,
      serviceCategoryId: this.serviceCategoryId === '__OTHER__' ? null : this.serviceCategoryId,
      customCategoryName: this.serviceCategoryId === '__OTHER__' ? this.customCategoryName.trim() : undefined,
      locationId: this.locationId === '__OTHER__' ? null : this.locationId,
      customLocationName: this.locationId === '__OTHER__' ? this.customLocationName.trim() : undefined,
      customLocationRegion: this.locationId === '__OTHER__' && this.customLocationRegion.trim() ? this.customLocationRegion.trim() : undefined,
      isRemote: this.isRemote,
      availabilityRequired: this.availabilityRequired === '__OTHER__' ? this.customAvailability.trim() : this.availabilityRequired,
      seniority: this.seniority,
      budgetMin: this.budgetMin,
      budgetMax: this.budgetMax,
      currency: 'ETB',
      skills: this.selectedSkills.map(s => ({
        skillId: s.skillId,
        customSkillName: s.customSkillName,
        requirement: s.requirement,
        weight: s.weight
      }))
    };

    const request$ = this.editingListingId
      ? this.apiService.updateListing(this.editingListingId, payload)
      : this.apiService.createListing(payload);

    request$.subscribe({
      next: (saved) => {
        if (publish && (!this.editingListingId || this.existingStatus === 'DRAFT')) {
          this.apiService.publishListing(saved.id).subscribe({
            next: () => {
              this.submitting = false;
              this.router.navigate(['/listings', saved.id]);
            },
            error: () => {
              this.submitting = false;
              this.router.navigate(['/listings', saved.id]);
            }
          });
        } else {
          this.submitting = false;
          this.router.navigate(['/listings', saved.id]);
        }
      },
      error: (err) => {
        this.submitting = false;
        this.errorMessage = err.error?.message || `Failed to ${this.editingListingId ? 'update' : 'create'} listing. Please check required fields.`;
      }
    });
  }
}
