import { useOrganization } from '../utils/useOrganization'

export function OrganizationFooter() {
  const org = useOrganization()
  return (
    <footer className="site-footer">
      <div className="page">
        {org?.name ? `${org.name}${org.address ? ` · ${org.address}` : ''}` : 'EventHub'}
      </div>
    </footer>
  )
}
