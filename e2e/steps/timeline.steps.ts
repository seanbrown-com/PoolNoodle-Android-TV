import { Then } from '@cucumber/cucumber'
import { byText, waitForVisible } from '@giejay/android-e2e-runner/ui'

Then('the video timeline has a title and no video results', async () => {
  await waitForVisible(byText('Timeline'))
  await waitForVisible(byText('No matching videos'))
})
