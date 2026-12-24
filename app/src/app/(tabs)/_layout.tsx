import { useWindowDimensions, type ColorValue } from 'react-native';
import { Slot, Tabs } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';

import { AuthGuard } from '@/components/auth-guard';
import { Fonts, Noir } from '@/constants/theme';

type IoniconName = React.ComponentProps<typeof Ionicons>['name'];

function TabIcon({ name, color }: { name: IoniconName; color: ColorValue }) {
  return <Ionicons name={name} size={21} color={typeof color === 'string' ? color : Noir.stone} />;
}

export default function TabLayout() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 1024;

  return (
    <AuthGuard>
      {isDesktop ? (
        <Slot />
      ) : (
        <Tabs
          screenOptions={{
            headerStyle: {
              backgroundColor: Noir.obsidianDeep,
              borderBottomWidth: 1,
              borderBottomColor: Noir.outline,
            },
            headerTintColor: Noir.champagne,
            headerTitleStyle: {
              color: Noir.parchment,
              fontFamily: Fonts.display,
              fontSize: 22,
              fontWeight: '400',
            },
            headerShadowVisible: false,
            tabBarActiveTintColor: Noir.champagne,
            tabBarInactiveTintColor: Noir.stone,
            tabBarLabelStyle: {
              fontFamily: Fonts.body,
              fontSize: 11,
              lineHeight: 14,
              fontWeight: '500',
              marginBottom: 2,
            },
            tabBarStyle: {
              backgroundColor: Noir.obsidianDeep,
              borderTopColor: Noir.outline,
              borderTopWidth: 1,
              height: 66,
              paddingTop: 6,
              paddingBottom: 10,
            },
          }}
        >
          <Tabs.Screen
            name="index"
            options={{
              title: 'Dashboard',
              tabBarIcon: ({ color }) => <TabIcon name="grid-outline" color={color ?? Noir.stone} />,
            }}
          />
          <Tabs.Screen
            name="cases"
            options={{
              title: 'Cases',
              tabBarIcon: ({ color }) => <TabIcon name="briefcase-outline" color={color ?? Noir.stone} />,
            }}
          />
          <Tabs.Screen
            name="diary"
            options={{
              title: 'Diary',
              tabBarIcon: ({ color }) => <TabIcon name="book-outline" color={color ?? Noir.stone} />,
            }}
          />
          <Tabs.Screen
            name="calendar"
            options={{
              title: 'Calendar',
              tabBarIcon: ({ color }) => <TabIcon name="calendar-outline" color={color ?? Noir.stone} />,
            }}
          />
          <Tabs.Screen
            name="more"
            options={{
              title: 'More',
              tabBarIcon: ({ color }) => <TabIcon name="menu-outline" color={color ?? Noir.stone} />,
            }}
          />
        </Tabs>
      )}
    </AuthGuard>
  );
}
