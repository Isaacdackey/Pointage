import { escapeHtml } from './security.utils';

describe('security.utils - escapeHtml', () => {
  it('should neutralize XSS script and image payloads', () => {
    expect(escapeHtml('<img src=x onerror=alert(1)>')).toBe('&lt;img src=x onerror=alert(1)&gt;');
    expect(escapeHtml('Site "Test" & \'Demo\'')).toBe('Site &quot;Test&quot; &amp; &#039;Demo&#039;');
  });

  it('should handle null and undefined safely', () => {
    expect(escapeHtml(null)).toBe('');
    expect(escapeHtml(undefined)).toBe('');
  });
});
