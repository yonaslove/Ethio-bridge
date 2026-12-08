import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EvaluationComponent } from './evaluation.component';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiService } from '../../services/api.service';
import { of } from 'rxjs';

describe('EvaluationComponent', () => {
  let component: EvaluationComponent;
  let fixture: ComponentFixture<EvaluationComponent>;
  let apiServiceSpy: jasmine.SpyObj<ApiService>;

  const row = {
    queryCount: 40,
    keywordP5: 0.62,
    aiP5: 0.86,
    deltaMean: 0.24,
    ci95: [0.18, 0.3],
    keywordNdcg5: 0.65,
    aiNdcg5: 0.89,
    latencyP95Ms: 22.4
  };
  const mockReport = {
    datasetSize: 120,
    candidatePoolSizePerQuery: 30,
    totalEvaluatedPairs: 3600,
    rubric: 'Precision@5 & NDCG@5',
    isSampleData: false,
    results: {
      Employment: row,
      Freelancing: row,
      'Local services': row,
      Overall: { ...row, queryCount: 120 }
    },
    failureCaseExample: { query: 'q', issue: 'i', mitigation: 'm' }
  };

  beforeEach(async () => {
    apiServiceSpy = jasmine.createSpyObj('ApiService', ['getEvaluationReport']);
    apiServiceSpy.getEvaluationReport.and.returnValue(of(mockReport as any));

    await TestBed.configureTestingModule({
      imports: [EvaluationComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ApiService, useValue: apiServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(EvaluationComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create EvaluationComponent and load evaluation metrics', () => {
    expect(component).toBeTruthy();
    expect(component.report?.datasetSize).toBe(120);
    expect(component.report?.totalEvaluatedPairs).toBe(3600);
  });
});
