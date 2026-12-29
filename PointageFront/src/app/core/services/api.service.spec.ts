import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiService, BackendDeadline } from './api.service';

describe('ApiService', () => {
  let service: ApiService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(ApiService);
  });

  it('should map backend ScheduledDeadline contract to frontend model', () => {
    const raw: BackendDeadline = {
      id: 12,
      vehicleId: 5,
      vehicleReg: 'DK-4920-BA',
      type: 'ASSURANCE',
      title: 'Assurance AXA',
      dueDate: '2026-12-31',
      reminderLeadDays: 7,
      providerOrPolicyNumber: 'AXA-POL-99',
      status: 'URGENT'
    };

    const mapped = service.mapDeadlineFromApi(raw);
    expect(mapped.id).toBe('12');
    expect(mapped.vehicleId).toBe('5');
    expect(mapped.provider).toBe('AXA-POL-99');
    expect(mapped.status).toBe('EN_ALERTE');
  });
});
